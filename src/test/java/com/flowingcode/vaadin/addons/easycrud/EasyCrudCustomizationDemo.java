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
import com.flowingcode.vaadin.addons.easyform.EasyForm;
import com.flowingcode.vaadin.addons.easyform.EasyForm.EasyFormI18n;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@DemoSource
@PageTitle("Customization")
@SuppressWarnings("serial")
@Route(value = "easy-crud/customization", layout = EasyCrudDemoView.class)
public class EasyCrudCustomizationDemo extends Div {

  //#if vaadin eq 0
  private final Html description = new Html("""
      <div>The texts come from <code>EasyCrudI18n</code>, here in Spanish, including the
      <b>Activo</b> filter, which can be left unset. The forms and the grid are configured through
      their own API: the dialog hides the id, and the delete confirmation names the person.</div>
      """);
  //#endif

  public EasyCrudCustomizationDemo() {
    add(description); //hide-source

    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new PersonService());

    crud.setI18n(new EasyCrudI18n()
        .setSearch("Buscar")
        .setClear("Limpiar")
        .setCreate("Nueva persona")
        .setEdit("Editar")
        .setDelete("Eliminar")
        .setAny("Todos")
        .setYes("Sí")
        .setNo("No")
        .setCreateDialogTitle("Nueva persona")
        .setEditDialogTitle("Editar persona")
        .setDeleteConfirmationConfirm("Eliminar")
        .setDeleteConfirmationCancel("Cancelar"));

    crud.getFilterForm().configureField("firstName").withLabel("Nombre");
    crud.getFilterForm().configureField("lastName").withLabel("Apellido");
    crud.getFilterForm().configureField("ageFrom").withLabel("Edad desde");
    crud.getFilterForm().configureField("ageTo").withLabel("Edad hasta");
    crud.getFilterForm().configureField("active").withLabel("Activo");

    crud.getGrid().hideColumns("id", "birthDate");
    crud.getGrid().setColumnOrder("firstName", "lastName", "email", "age", "active");
    crud.getGrid().getColumn("firstName").setHeader("Nombre");
    crud.getGrid().getColumn("lastName").setHeader("Apellido");
    crud.getGrid().getColumn("age").setHeader("Edad");
    crud.getGrid().getColumn("active").setHeader("Activo");

    EasyForm<Person> entityForm = crud.getEntityForm();
    entityForm.setVisibleFields("firstName", "lastName", "email", "age", "birthDate", "active");
    entityForm.setI18n(new EasyFormI18n().setSave("Guardar").setCancel("Cancelar"));
    entityForm.configureField("firstName").withLabel("Nombre")
        .asRequired("El nombre es obligatorio");
    entityForm.configureField("lastName").withLabel("Apellido");
    entityForm.configureField("age").withLabel("Edad");
    entityForm.configureField("birthDate").withLabel("Fecha de nacimiento");
    entityForm.configureField("active").withLabel("Activo");

    // Replaces the default confirmation, and keeps the button texts from EasyCrudI18n
    crud.setDeleteConfirmation("Eliminar persona",
        person -> "¿Eliminar a " + person.getFirstName() + " " + person.getLastName() + "?");

    add(crud);
  }
}
