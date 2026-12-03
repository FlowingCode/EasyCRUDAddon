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

import com.flowingcode.backendcore.model.Identifiable;
import com.flowingcode.backendcore.model.filter.BaseFilter;
import com.flowingcode.backendcore.model.filter.BaseFilter.Order;
import com.flowingcode.vaadin.addons.easycrud.CrudService;
import com.vaadin.flow.data.provider.QuerySortOrder;
import com.vaadin.flow.data.provider.SortDirection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A {@link CrudService} that adapts a BackendCore
 * {@link com.flowingcode.backendcore.service.CrudService CrudService}, so that an Easy CRUD runs
 * over an existing BackendCore service, with its validations, conversions and transactions. The
 * filter is a BackendCore {@link BaseFilter}, which carries its own criteria.
 *
 * <pre>{@code
 * new EasyCrud<>(Person.class, PersonFilter.class, new BackendCoreCrudServiceAdapter<>(personService));
 * }</pre>
 *
 * <p>The BackendCore service must implement the {@link BaseFilter} overloads of {@code filter} and
 * {@code count}, as the services built on its {@code CrudServiceMixin} or
 * {@code ConversionCrudServiceMixin} do. Spring's {@code JpaCrudService} does not implement them.
 *
 * <p>This class is the only part of Easy CRUD that uses BackendCore, which is an optional
 * dependency: consumers who use it declare {@code backend-core-model} and
 * {@code backend-core-business} themselves.
 *
 * <p>The filter properties must have plain {@code void} setters: a chained setter is not seen as
 * a setter, so the filter form would not show that property. For the same reason the form never
 * shows the paging and sorting properties of {@link BaseFilter}, which this class sets on each
 * query.
 *
 * <p>Easy CRUD services are {@link java.io.Serializable}, so the adapted service must be
 * serializable too if the session is serialized.
 *
 * @param <T> the entity type
 * @param <K> the type of the id of the entity
 * @param <F> the filter type
 */
@SuppressWarnings("serial")
public class BackendCoreCrudServiceAdapter<T extends Identifiable<K>, K, F extends BaseFilter>
    implements CrudService<T, F> {

  private final com.flowingcode.backendcore.service.CrudService<T, K> service;

  /**
   * Creates an adapter of the given BackendCore service.
   *
   * @param service the BackendCore service that runs every operation
   */
  public BackendCoreCrudServiceAdapter(
      com.flowingcode.backendcore.service.CrudService<T, K> service) {
    this.service = Objects.requireNonNull(service, "service");
  }

  /**
   * {@inheritDoc}
   *
   * <p>Sets the paging and the sort orders of the filter, replacing any previous ones, and passes
   * it to the {@code filter(BaseFilter)} of the service.
   */
  @Override
  public List<T> find(F filter, int offset, int limit, List<QuerySortOrder> sortOrders) {
    filter.setFirstResult(offset);
    filter.setMaxResult(limit);
    Map<String, Order> orders = new LinkedHashMap<>();
    sortOrders.forEach(order -> orders.put(order.getSorted(),
        order.getDirection() == SortDirection.DESCENDING ? Order.DESC : Order.ASC));
    filter.setOrders(orders);
    return service.filter(filter);
  }

  /**
   * {@inheritDoc}
   *
   * <p>Clears the paging of the filter, since the count is over the whole result, and passes it to
   * the {@code count(BaseFilter)} of the service.
   */
  @Override
  public int count(F filter) {
    filter.setFirstResult(null);
    filter.setMaxResult(null);
    return Math.toIntExact(service.count(filter));
  }

  /**
   * {@inheritDoc}
   *
   * <p>Creates the entity with the {@code save} of the service if it has no id, or updates it with
   * the {@code update} of the service otherwise. Then returns the stored entity, read back with
   * {@code findById}: it has what the persistence layer set on it, such as a generated id or a new
   * {@code @Version}, so the next edit starts from it.
   */
  @Override
  public T save(T entity) {
    K id = entity.getId();
    if (id == null) {
      id = service.save(entity);
    } else {
      service.update(entity);
    }
    K savedId = id;
    return service.findById(savedId).orElseThrow(
        () -> new IllegalStateException("The saved entity " + savedId + " was not found"));
  }

  /**
   * {@inheritDoc}
   *
   * <p>Deletes the entity with the {@code delete} of the service.
   */
  @Override
  public void delete(T entity) {
    service.delete(entity);
  }
}
