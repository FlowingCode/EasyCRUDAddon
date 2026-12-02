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

import com.vaadin.flow.data.provider.QuerySortOrder;
import java.io.Serializable;
import java.util.List;

/**
 * The data layer of an {@link EasyCrud}. It is the only place that knows the persistence
 * mechanism: turning the filter into a query, paging, sorting and writing are all up to the
 * implementation.
 *
 * @param <T> the entity type
 * @param <F> the filter type
 */
public interface CrudService<T, F> extends Serializable {

  /**
   * Finds the entities matching the given filter, with pagination and sorting.
   *
   * @param filter the filter bean, populated from the filter form; never {@code null}, though any
   *        of its properties may be {@code null}, meaning "unconstrained"
   * @param offset the index of the first result
   * @param limit the maximum number of results
   * @param sortOrders the sort orders; each {@link QuerySortOrder#getSorted()} is a property name
   *        of the entity type
   * @return the matching entities
   */
  List<T> find(F filter, int offset, int limit, List<QuerySortOrder> sortOrders);

  /**
   * Counts the entities matching the given filter, ignoring pagination.
   *
   * @param filter the filter bean; never {@code null}
   * @return the number of matching entities
   */
  int count(F filter);

  /**
   * Saves an entity, creating or updating it.
   *
   * @param entity the entity to save
   * @return the saved instance
   */
  T save(T entity);

  /**
   * Deletes an entity.
   *
   * @param entity the entity to delete
   */
  void delete(T entity);
}
