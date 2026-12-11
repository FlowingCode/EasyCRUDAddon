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

import com.flowingcode.vaadin.addons.easyform.EasyForm;
import com.flowingcode.vaadin.addons.easygrid.EasyGrid;
import com.vaadin.flow.component.Component;
import java.io.Serializable;

/**
 * Lays out the filter form, the toolbar and the grid of an {@link EasyCrud}. The default layout
 * puts the toolbar at the end of the button bar of the filter form, above the grid, or between the
 * collapsible panel and the grid when the filter form is collapsible.
 *
 * @param <T> the entity type
 * @param <F> the filter type
 * @see EasyCrud#setSearchViewFactory(SearchViewFactory)
 */
@FunctionalInterface
public interface SearchViewFactory<T, F> extends Serializable {

  /**
   * Creates the component that holds the given parts of the CRUD.
   *
   * @param filterForm the filter form
   * @param grid the grid
   * @param toolbar the toolbar with the New button
   * @return the component, not {@code null}
   */
  Component createSearchView(EasyForm<F> filterForm, EasyGrid<T> grid, Component toolbar);
}
