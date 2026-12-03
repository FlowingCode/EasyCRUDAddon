/*-
 * #%L
 * Easy CRUD Add-on
 * %%
 * Copyright (C) 2026 Flowing Code
 * %%
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * #L%
 */
package com.flowingcode.vaadin.addons.easycrud.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.flowingcode.backendcore.model.filter.BaseFilter;
import com.flowingcode.backendcore.service.CrudService;
import com.flowingcode.vaadin.addons.easycrud.EasyCrud;
import com.flowingcode.vaadin.addons.easycrud.backendcore.BackendCoreCrudServiceAdapter;
import com.flowingcode.vaadin.addons.easycrud.backendcore.Employee;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasValue;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.data.provider.QuerySortOrder;
import com.vaadin.flow.data.provider.SortDirection;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Getter;
import lombok.Setter;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

@SuppressWarnings("serial")
public class BackendCoreCrudServiceAdapterTest {

  @Getter
  @Setter
  public static class TestFilter extends BaseFilter implements Serializable {
    private String firstName;
    private Boolean active;
  }

  /**
   * The calls to the BackendCore service: the paging and the orders of the filter of each query,
   * and the id of each write.
   */
  private final List<String> calls = new ArrayList<>();

  private final List<Employee> result = List.of(new Employee());

  /** What the service reads back after a save or an update. */
  private final Employee stored = new Employee();

  @SuppressWarnings("unchecked")
  private final CrudService<Employee, Long> service = (CrudService<Employee, Long>) Proxy
      .newProxyInstance(getClass().getClassLoader(), new Class<?>[] {CrudService.class},
          (proxy, method, args) -> {
            switch (method.getName()) {
              case "save":
                calls.add("save");
                return 7L;
              case "update":
                calls.add("update " + ((Employee) args[0]).getId());
                return null;
              case "findById":
                calls.add("findById " + args[0]);
                return Optional.of(stored);
              case "delete":
                calls.add("delete " + ((Employee) args[0]).getId());
                return null;
              case "filter":
              case "count":
                if (method.getParameterTypes()[0] == BaseFilter.class) {
                  BaseFilter filter = (BaseFilter) args[0];
                  calls.add(method.getName() + " " + filter.getFirstResult() + " "
                      + filter.getMaxResult() + " " + filter.getOrders());
                  return method.getName().equals("count") ? 42L : result;
                }
                // fall through: the deprecated QuerySpec overloads must not be called
              default:
                throw new UnsupportedOperationException(method.toString());
            }
          });

  private final BackendCoreCrudServiceAdapter<Employee, Long, TestFilter> adapter =
      new BackendCoreCrudServiceAdapter<>(service);

  /** Held here, since the current UI is only weakly referenced. */
  private UI ui;

  @Before
  public void setUp() {
    // Easy Grid reads the locale of the current UI when it creates its columns
    ui = new UI();
    ui.setLocale(Locale.ENGLISH);
    UI.setCurrent(ui);
  }

  @After
  public void tearDown() {
    UI.setCurrent(null);
  }

  private static Employee withId(Long id) {
    Employee employee = new Employee();
    employee.setId(id);
    return employee;
  }

  @Test
  public void rejectsANullService() {
    assertThrows(NullPointerException.class, () -> new BackendCoreCrudServiceAdapter<>(null));
  }

  @Test
  public void findPassesPagingAndOrdersToTheService() {
    List<Employee> found = adapter.find(new TestFilter(), 20, 10,
        List.of(new QuerySortOrder("lastName", SortDirection.ASCENDING),
            new QuerySortOrder("hireDate", SortDirection.DESCENDING)));

    assertSame(result, found);
    assertEquals(List.of("filter 20 10 {lastName=ASC, hireDate=DESC}"), calls);
  }

  @Test
  public void findReplacesTheOrdersOfAPreviousQuery() {
    TestFilter filter = new TestFilter();
    adapter.find(filter, 0, 10, List.of(new QuerySortOrder("lastName", SortDirection.ASCENDING)));
    adapter.find(filter, 0, 10, List.of(new QuerySortOrder("email", SortDirection.ASCENDING)));
    adapter.find(filter, 0, 10, List.of());

    assertEquals("filter 0 10 {email=ASC}", calls.get(1));
    assertEquals("filter 0 10 {}", calls.get(2));
  }

  @Test
  public void countClearsThePaging() {
    TestFilter filter = new TestFilter();
    adapter.find(filter, 20, 10, List.of());

    assertEquals(42, adapter.count(filter));
    assertEquals("count null null {}", calls.get(1));
  }

  @Test
  public void saveCreatesAnEntityWithNoIdAndReturnsTheStoredOne() {
    assertSame(stored, adapter.save(withId(null)));
    assertEquals(List.of("save", "findById 7"), calls);
  }

  @Test
  public void saveUpdatesAnEntityWithAnIdAndReturnsTheStoredOne() {
    assertSame(stored, adapter.save(withId(5L)));
    assertEquals(List.of("update 5", "findById 5"), calls);
  }

  @Test
  public void deleteDeletesThroughTheService() {
    adapter.delete(withId(5L));
    assertEquals(List.of("delete 5"), calls);
  }

  @Test
  public void crudOverTheAdapterQueriesTheService() {
    EasyCrud<Employee, TestFilter> crud =
        new EasyCrud<>(Employee.class, TestFilter.class, adapter);
    calls.clear();

    List<Employee> items =
        crud.getGrid().getLazyDataView().getItems().collect(Collectors.toList());

    assertEquals(result, items);
    assertEquals(List.of("count null null {}", "filter 0 42 {}"), calls);
  }

  @Test
  public void filterFormShowsOnlyTheFieldsOfTheSubclass() {
    EasyCrud<Employee, TestFilter> crud =
        new EasyCrud<>(Employee.class, TestFilter.class, adapter);

    List<String> labels = descendants(crud.getFilterForm()).filter(HasValue.class::isInstance)
        .map(field -> field.getElement().getProperty("label")).collect(Collectors.toList());

    assertEquals(List.of("First Name", "Active"), labels);
  }

  @Test
  public void filterSerializesWithItsOwnProperties() throws Exception {
    TestFilter filter = new TestFilter();
    filter.setFirstName("Ana");
    filter.setActive(true);
    filter.setFirstResult(10);
    filter.addOrder("lastName");

    TestFilter copy = roundTrip(filter);

    assertEquals("Ana", copy.getFirstName());
    assertEquals(Boolean.TRUE, copy.getActive());
    // BaseFilter is not Serializable, so its paging and orders are not kept; each query sets them
    assertNull(copy.getFirstResult());
    assertEquals(Map.of(), copy.getOrders());
  }

  @Test
  public void crudOverTheAdapterOfASerializableServiceSerializes() throws Exception {
    InvocationHandler handler = (InvocationHandler & Serializable) (proxy, method, args) -> {
      throw new UnsupportedOperationException(method.toString());
    };
    @SuppressWarnings("unchecked")
    CrudService<Employee, Long> serializable = (CrudService<Employee, Long>) Proxy.newProxyInstance(
        getClass().getClassLoader(), new Class<?>[] {CrudService.class, Serializable.class},
        handler);
    BackendCoreCrudServiceAdapter<Employee, Long, TestFilter> serializableAdapter =
        new BackendCoreCrudServiceAdapter<>(serializable);
    roundTrip(new EasyCrud<>(Employee.class, TestFilter.class, serializableAdapter));
  }

  @Test
  public void onlyTheBackendCorePackageUsesBackendCore() throws IOException {
    Path main = Paths.get("src/main/java");
    Path backendcore = main.resolve("com/flowingcode/vaadin/addons/easycrud/backendcore");
    List<Path> offenders;
    try (Stream<Path> files = Files.walk(main)) {
      offenders = files.filter(file -> file.toString().endsWith(".java"))
          .filter(file -> !file.startsWith(backendcore))
          .filter(file -> read(file).contains("com.flowingcode.backendcore"))
          .collect(Collectors.toList());
    }
    assertTrue("BackendCore used outside its package: " + offenders, offenders.isEmpty());
  }

  private static String read(Path file) {
    try {
      return Files.readString(file);
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private static Stream<Component> descendants(Component component) {
    return Stream.concat(Stream.of(component),
        component.getChildren().flatMap(BackendCoreCrudServiceAdapterTest::descendants));
  }

  @SuppressWarnings("unchecked")
  private static <X> X roundTrip(X object) throws IOException, ClassNotFoundException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
      out.writeObject(object);
    }
    try (ObjectInputStream in =
        new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
      return (X) in.readObject();
    }
  }
}
