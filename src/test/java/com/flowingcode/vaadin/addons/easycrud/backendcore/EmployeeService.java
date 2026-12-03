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

import com.flowingcode.backendcore.dao.CrudDao;
import com.flowingcode.backendcore.model.filter.BaseFilter;
import com.flowingcode.backendcore.service.CrudServiceMixin;
import jakarta.persistence.EntityManager;
import java.io.Serializable;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The BackendCore service of the BackendCore demo, built on {@link CrudServiceMixin} over the DAO.
 * Easy CRUD uses it through a {@link BackendCoreCrudServiceAdapter}.
 *
 * <p>In an application, a container such as Spring runs the {@code @Transactional} methods of the
 * mixin in a transaction. The demo has no container, so this class opens the transactions itself.
 */
@SuppressWarnings("serial")
public class EmployeeService
    implements CrudServiceMixin<Employee, Long>, Serializable, AutoCloseable {

  // the entity manager is not serializable, and is opened again when needed
  private transient EntityManager entityManager;

  /**
   * Opens the entity manager of the service.
   *
   * @return a new entity manager
   */
  protected EntityManager createEntityManager() {
    return DemoDatabase.createEntityManager();
  }

  private EntityManager entityManager() {
    if (entityManager == null) {
      entityManager = createEntityManager();
    }
    return entityManager;
  }

  @Override
  public CrudDao<Employee, Long> getCrudDao() {
    return new EmployeeDao(entityManager());
  }

  @Override
  public Optional<Employee> findById(Long id) {
    return andClear(() -> CrudServiceMixin.super.findById(id));
  }

  @Override
  public List<Employee> filter(BaseFilter filter) {
    return andClear(() -> CrudServiceMixin.super.filter(filter));
  }

  @Override
  public long count(BaseFilter filter) {
    return andClear(() -> CrudServiceMixin.super.count(filter));
  }

  @Override
  public Long save(Employee entity) {
    return inTransaction(() -> CrudServiceMixin.super.save(entity));
  }

  @Override
  public void update(Employee entity) {
    inTransaction(() -> {
      CrudServiceMixin.super.update(entity);
      return null;
    });
  }

  @Override
  public void delete(Employee entity) {
    inTransaction(() -> {
      CrudServiceMixin.super.delete(entity);
      return null;
    });
  }

  private <R> R inTransaction(Supplier<R> work) {
    return andClear(() -> {
      EntityManager em = entityManager();
      em.getTransaction().begin();
      try {
        R result = work.get();
        em.getTransaction().commit();
        return result;
      } finally {
        if (em.getTransaction().isActive()) {
          em.getTransaction().rollback();
        }
      }
    });
  }

  /**
   * Runs the work, then detaches every entity it loaded. The grid holds its own copies, so nothing
   * stays managed between requests, and the next query reads what other sessions saved meanwhile.
   */
  private <R> R andClear(Supplier<R> work) {
    try {
      return work.get();
    } finally {
      entityManager().clear();
    }
  }

  @Override
  public void close() {
    if (entityManager != null) {
      entityManager.close();
      entityManager = null;
    }
  }
}
