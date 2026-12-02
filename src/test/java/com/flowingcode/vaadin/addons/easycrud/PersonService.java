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
package com.flowingcode.vaadin.addons.easycrud;

import com.vaadin.flow.data.binder.BeanPropertySet;
import com.vaadin.flow.data.binder.PropertySet;
import com.vaadin.flow.data.provider.QuerySortOrder;
import com.vaadin.flow.data.provider.SortDirection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import lombok.Setter;

/** In-memory {@link CrudService} used by the Easy CRUD demos. */
@SuppressWarnings("serial")
public class PersonService implements CrudService<Person, PersonFilter> {

  private static final String[] FIRST_NAMES =
      {"Ana", "Bruno", "Carla", "Diego", "Elena", "Facundo", "Gabriela", "Hernán", "Inés", "Juan"};

  private static final String[] LAST_NAMES =
      {"García", "López", "Martínez", "Pérez", "Romero", "Sosa", "Torres", "Vega"};

  private final List<Person> people = new ArrayList<>();

  private long nextId = 1;

  /** When set, {@link #save} and {@link #delete} fail, to show the error handling. */
  @Setter
  private boolean failing;

  /** Creates a service holding a fixed set of sample people. */
  public PersonService() {
    for (int i = 0; i < 60; i++) {
      String firstName = FIRST_NAMES[i % FIRST_NAMES.length];
      String lastName = LAST_NAMES[i % LAST_NAMES.length];
      int age = 18 + i * 7 % 60;
      save(new Person(null, firstName, lastName,
          (firstName + "." + lastName + i + "@example.com").toLowerCase(), age,
          LocalDate.of(2026 - age, 1 + i % 12, 1 + i % 28), i % 4 != 0));
    }
  }

  @Override
  public List<Person> find(PersonFilter filter, int offset, int limit,
      List<QuerySortOrder> sortOrders) {
    return filter(filter).sorted(comparator(sortOrders)).skip(offset).limit(limit).toList();
  }

  @Override
  public int count(PersonFilter filter) {
    return (int) filter(filter).count();
  }

  @Override
  public Person save(Person entity) {
    checkFailing();
    if (entity.getId() == null) {
      entity.setId(nextId++);
      people.add(entity);
    }
    return entity;
  }

  @Override
  public void delete(Person entity) {
    checkFailing();
    people.removeIf(person -> person.getId().equals(entity.getId()));
  }

  private void checkFailing() {
    if (failing) {
      throw new IllegalStateException("Simulated service failure");
    }
  }

  private Stream<Person> filter(PersonFilter filter) {
    return people.stream()
        .filter(contains(filter.getFirstName(), Person::getFirstName))
        .filter(contains(filter.getLastName(), Person::getLastName))
        .filter(p -> filter.getAgeFrom() == null || p.getAge() >= filter.getAgeFrom())
        .filter(p -> filter.getAgeTo() == null || p.getAge() <= filter.getAgeTo())
        .filter(p -> filter.getActive() == null || filter.getActive().equals(p.getActive()));
  }

  private static Predicate<Person> contains(String text, Function<Person, String> getter) {
    if (text == null || text.isBlank()) {
      return p -> true;
    }
    String lowerCase = text.toLowerCase();
    return p -> getter.apply(p) != null && getter.apply(p).toLowerCase().contains(lowerCase);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static Comparator<Person> comparator(List<QuerySortOrder> sortOrders) {
    PropertySet<Person> properties = BeanPropertySet.get(Person.class);
    Comparator<Person> comparator = (a, b) -> 0;
    for (QuerySortOrder order : sortOrders) {
      var getter = properties.getProperty(order.getSorted()).orElseThrow().getGetter();
      Comparator<Person> byProperty = Comparator.comparing(p -> (Comparable) getter.apply(p),
          Comparator.nullsLast(Comparator.naturalOrder()));
      comparator = comparator.thenComparing(
          order.getDirection() == SortDirection.DESCENDING ? byProperty.reversed() : byProperty);
    }
    return comparator.thenComparing(Person::getId);
  }
}
