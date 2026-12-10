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
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@DemoSource
@PageTitle("Layout")
@SuppressWarnings("serial")
@Route(value = "easy-crud/layout", layout = EasyCrudDemoView.class)
public class EasyCrudLayoutDemo extends Div {

  //#if vaadin eq 0
  private final Html description = new Html("""
      <div>The layout and the dialog come from two factories. Here the toolbar is below the grid,
      the dialog is narrower, with its own title, and the filters are collapsible and start
      collapsed.
      Press <b>Filters</b> to show them, and <b>New</b> or a pencil to open the dialog.</div>
      """);
  //#endif

  public EasyCrudLayoutDemo() {
    add(description); //hide-source

    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new PersonService());

    // The toolbar below the grid
    crud.setSearchViewFactory((filterForm, grid, toolbar) -> {
      VerticalLayout layout = new VerticalLayout(filterForm, grid, toolbar);
      layout.setPadding(false);
      return layout;
    });

    // Collapsible filters, starting collapsed
    crud.setFilterCollapsible(true);
    crud.getFilterDetails().setOpened(false);

    // The CRUD still wires Save and Cancel, so the factory only builds the dialog
    crud.setDialogFactory((entityForm, mode) -> {
      Dialog dialog = new Dialog(entityForm);
      dialog.setHeaderTitle(mode == CrudMode.CREATE ? "New person" : "Edit person");
      dialog.setWidth("480px");
      return dialog;
    });

    add(crud);
  }
}
