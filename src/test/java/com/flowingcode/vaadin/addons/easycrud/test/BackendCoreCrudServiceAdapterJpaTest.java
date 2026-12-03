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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

import com.flowingcode.backendcore.service.validation.CreationValidator;
import com.flowingcode.backendcore.validation.CreationValidationException;
import com.flowingcode.backendcore.validation.ValidationSupport;
import com.flowingcode.backendcore.validation.Validator;
import com.flowingcode.vaadin.addons.easycrud.backendcore.BackendCoreCrudServiceAdapter;
import com.flowingcode.vaadin.addons.easycrud.backendcore.Employee;
import com.flowingcode.vaadin.addons.easycrud.backendcore.EmployeeFilter;
import com.flowingcode.vaadin.addons.easycrud.backendcore.EmployeeService;
import com.vaadin.flow.data.provider.QuerySortOrder;
import com.vaadin.flow.data.provider.SortDirection;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * Runs {@link BackendCoreCrudServiceAdapter} over the BackendCore service of the demo, its JPA DAO
 * and an in-memory H2 database.
 */
@SuppressWarnings("serial")
public class BackendCoreCrudServiceAdapterJpaTest {

  private static EntityManagerFactory factory;

  private EntityManager entityManager;

  private BackendCoreCrudServiceAdapter<Employee, Long, EmployeeFilter> adapter;

  /** The ids of the rows, in the order they were inserted. */
  private List<Long> ids;

  /** The service of the demo, over the database of this test. */
  private class TestService extends EmployeeService {
    @Override
    protected EntityManager createEntityManager() {
      return factory.createEntityManager();
    }
  }

  /** A service that does not create an employee with no email. */
  private class ValidatingService extends TestService implements ValidationSupport<Employee> {
    @Override
    public List<Validator<Employee>> getValidators() {
      return List.of(CreationValidator.forCondition(employee -> employee.getEmail() != null,
          "email.required"));
    }
  }

  private TestService service;

  @BeforeClass
  public static void openDatabase() {
    factory = Persistence.createEntityManagerFactory("easy-crud-test");
  }

  @AfterClass
  public static void closeDatabase() {
    factory.close();
  }

  @Before
  public void setUp() {
    entityManager = factory.createEntityManager();
    List<Employee> rows = List.of(
        employee("Ana", "Garcia", LocalDate.of(2020, 1, 10), true),
        employee("ana", "Lopez", LocalDate.of(2021, 5, 1), false),
        employee("Bruno", "Garcia", LocalDate.of(2022, 3, 15), true),
        employee("Carla", "Garcia", LocalDate.of(2023, 7, 20), true),
        employee("Diego", "Perez", LocalDate.of(2024, 2, 1), true));
    entityManager.getTransaction().begin();
    entityManager.createQuery("delete from Employee").executeUpdate();
    rows.forEach(entityManager::persist);
    entityManager.getTransaction().commit();
    entityManager.clear();
    ids = rows.stream().map(Employee::getId).collect(Collectors.toList());
    service = new TestService();
    adapter = new BackendCoreCrudServiceAdapter<>(service);
  }

  @After
  public void tearDown() {
    service.close();
    entityManager.close();
  }

  private static Employee employee(String firstName, String lastName, LocalDate hireDate,
      boolean active) {
    return new Employee(null, firstName, lastName, (firstName + "@example.com").toLowerCase(),
        hireDate, active, null);
  }

  /** Sorts by hire date, which is unique in the rows of this test, so the order is certain. */
  private static final QuerySortOrder BY_HIRE_DATE =
      new QuerySortOrder("hireDate", SortDirection.ASCENDING);

  /** Returns the employee hired first, through the given adapter. */
  private static Employee first(
      BackendCoreCrudServiceAdapter<Employee, Long, EmployeeFilter> adapter) {
    return adapter.find(new EmployeeFilter(), 0, 1, List.of(BY_HIRE_DATE)).get(0);
  }

  /** Finds through the adapter and returns the indexes of the rows found. */
  private List<Integer> find(EmployeeFilter filter, int offset, int limit,
      QuerySortOrder... sortOrders) {
    return adapter.find(filter, offset, limit, Arrays.asList(sortOrders)).stream()
        .map(employee -> ids.indexOf(employee.getId())).collect(Collectors.toList());
  }

  @Test
  public void filtersByNameIgnoringCase() {
    EmployeeFilter filter = new EmployeeFilter();
    filter.setFirstName("ANA");

    assertEquals(2, adapter.count(filter));
    assertEquals(List.of(0, 1), find(filter, 0, 10, BY_HIRE_DATE));
  }

  @Test
  public void filtersByDateRange() {
    EmployeeFilter filter = new EmployeeFilter();
    filter.setHiredFrom(LocalDate.of(2021, 1, 1));
    filter.setHiredTo(LocalDate.of(2023, 12, 31));

    assertEquals(3, adapter.count(filter));
    assertEquals(List.of(1, 2, 3), find(filter, 0, 10, BY_HIRE_DATE));
  }

  @Test
  public void filtersByBoolean() {
    EmployeeFilter filter = new EmployeeFilter();
    filter.setActive(false);

    assertEquals(1, adapter.count(filter));
    assertEquals(List.of(1), find(filter, 0, 10, BY_HIRE_DATE));
  }

  @Test
  public void pagesThroughTheResults() {
    EmployeeFilter filter = new EmployeeFilter();

    assertEquals(List.of(0, 1), find(filter, 0, 2, BY_HIRE_DATE));
    assertEquals(List.of(2, 3), find(filter, 2, 2, BY_HIRE_DATE));
    assertEquals(List.of(4), find(filter, 4, 2, BY_HIRE_DATE));
  }

  @Test
  public void sortsDescending() {
    EmployeeFilter filter = new EmployeeFilter();

    assertEquals(List.of(4, 3, 2, 1, 0),
        find(filter, 0, 10, new QuerySortOrder("hireDate", SortDirection.DESCENDING)));
  }

  @Test
  public void countIgnoresThePagingOfThePreviousFind() {
    EmployeeFilter filter = new EmployeeFilter();
    find(filter, 2, 2, BY_HIRE_DATE);

    assertEquals(5, adapter.count(filter));
  }

  @Test
  public void createsEditsTwiceAndDeletes() {
    Employee created = adapter.save(employee("Elena", "Diaz", LocalDate.of(2025, 1, 1), true));
    assertNotNull(created.getId());
    assertEquals(6, adapter.count(new EmployeeFilter()));

    created.setLastName("Gomez");
    Employee edited = adapter.save(created);
    // fails on a stale version if save returned the instance it was given
    edited.setLastName("Ruiz");
    Employee editedAgain = adapter.save(edited);
    assertEquals("Ruiz", entityManager.find(Employee.class, created.getId()).getLastName());
    entityManager.clear();

    adapter.delete(editedAgain);
    assertEquals(5, adapter.count(new EmployeeFilter()));
  }

  @Test
  public void rejectsAStaleCopy() {
    Employee first = first(adapter);
    Employee stale = first(adapter);
    first.setLastName("Saved");
    adapter.save(first);

    stale.setLastName("Lost");
    assertThrows(RuntimeException.class, () -> adapter.save(stale));
    assertEquals("Saved", first(adapter).getLastName());
  }

  @Test
  public void runsTheValidationsOfTheService() {
    try (ValidatingService validatingService = new ValidatingService()) {
      BackendCoreCrudServiceAdapter<Employee, Long, EmployeeFilter> validating =
          new BackendCoreCrudServiceAdapter<>(validatingService);

      Employee noEmail = employee("Elena", "Diaz", LocalDate.of(2025, 1, 1), true);
      noEmail.setEmail(null);
      assertThrows(CreationValidationException.class, () -> validating.save(noEmail));
      assertEquals(5, adapter.count(new EmployeeFilter()));
    }
  }

  @Test
  public void demoServiceReadsWhatAnotherSessionSaved() {
    try (EmployeeService mine = new EmployeeService();
        EmployeeService other = new EmployeeService()) {
      BackendCoreCrudServiceAdapter<Employee, Long, EmployeeFilter> mineAdapter =
          new BackendCoreCrudServiceAdapter<>(mine);
      BackendCoreCrudServiceAdapter<Employee, Long, EmployeeFilter> otherAdapter =
          new BackendCoreCrudServiceAdapter<>(other);
      String firstName = first(mineAdapter).getFirstName();

      Employee changed = first(otherAdapter);
      changed.setFirstName("Changed");
      Employee saved = otherAdapter.save(changed);
      try {
        assertEquals("Changed", first(mineAdapter).getFirstName());
      } finally {
        // a second save of the returned entity, which needs its new version
        saved.setFirstName(firstName);
        otherAdapter.save(saved);
      }
      assertEquals(firstName, first(mineAdapter).getFirstName());
    }
  }
}
