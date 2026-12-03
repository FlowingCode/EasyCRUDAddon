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
package com.flowingcode.vaadin.addons.easycrud.backendcore;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.time.LocalDate;

/** An in-memory H2 database with some employees, shared by every session of the demo. */
final class DemoDatabase {

  private static final String[] FIRST_NAMES =
      {"Ana", "Bruno", "Carla", "Diego", "Elena", "Facundo", "Gabriela", "Hugo", "Ines", "Julian"};

  private static final String[] LAST_NAMES =
      {"Garcia", "Lopez", "Martinez", "Rodriguez", "Fernandez", "Perez", "Gomez", "Diaz"};

  private static EntityManagerFactory factory;

  private DemoDatabase() {}

  static synchronized EntityManager createEntityManager() {
    if (factory == null) {
      factory = Persistence.createEntityManagerFactory("easy-crud-demo");
      seed();
      Runtime.getRuntime().addShutdownHook(new Thread(factory::close));
    }
    return factory.createEntityManager();
  }

  private static void seed() {
    EntityManager em = factory.createEntityManager();
    try {
      em.getTransaction().begin();
      for (int i = 0; i < 40; i++) {
        String firstName = FIRST_NAMES[i % FIRST_NAMES.length];
        String lastName = LAST_NAMES[(i * 3) % LAST_NAMES.length];
        em.persist(new Employee(null, firstName, lastName,
            (firstName + "." + lastName + "@example.com").toLowerCase(),
            LocalDate.of(2015, 1, 1).plusDays(i * 97L), i % 4 != 0, null));
      }
      em.getTransaction().commit();
    } finally {
      em.close();
    }
  }
}
