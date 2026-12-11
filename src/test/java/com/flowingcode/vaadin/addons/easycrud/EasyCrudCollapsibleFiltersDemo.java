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

import com.flowingcode.vaadin.addons.demo.DemoSource;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@DemoSource
@PageTitle("Collapsible filters")
@SuppressWarnings("serial")
@Route(value = "easy-crud/collapsible-filters", layout = EasyCrudDemoView.class)
public class EasyCrudCollapsibleFiltersDemo extends Div {

  //#if vaadin eq 0
  private final Html description = new Html("""
      <div>The same CRUD with collapsible filters, which start collapsed to give more room to the
      grid. Press <b>Filters</b> to show or hide them. The <b>New</b> button moves to a row of its
      own, so that it stays visible while the filters are collapsed.</div>
      """);
  //#endif

  public EasyCrudCollapsibleFiltersDemo() {
    add(description); //hide-source

    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new PersonService());

    // Collapsible filters, starting collapsed
    crud.setFilterCollapsible(true);
    crud.getFilterDetails().setOpened(false);

    add(crud);
  }
}
