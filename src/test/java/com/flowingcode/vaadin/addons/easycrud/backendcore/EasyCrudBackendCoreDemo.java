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

import com.flowingcode.vaadin.addons.demo.DemoSource;
import com.flowingcode.vaadin.addons.easycrud.EasyCrud;
import com.flowingcode.vaadin.addons.easycrud.EasyCrudDemoView;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@DemoSource
@DemoSource(clazz = EmployeeFilter.class)
@DemoSource(clazz = EmployeeService.class)
@PageTitle("BackendCore")
@SuppressWarnings("serial")
@Route(value = "easy-crud/backend-core", layout = EasyCrudDemoView.class)
public class EasyCrudBackendCoreDemo extends Div {

  //#if vaadin eq 0
  private final Html description = new Html("""
      <div>The same CRUD over a JPA entity, with the optional BackendCore integration.
      <code>EmployeeFilter</code> extends <code>BaseFilter</code>, and its annotations turn each
      filter into a query condition: the names match ignoring case, and the two dates bound the
      hire date. <code>EmployeeService</code> is a BackendCore service, and
      <code>BackendCoreCrudServiceAdapter</code> adapts it to Easy CRUD, so the CRUD runs through
      the service, with its validations and transactions.</div>
      """);
  //#endif

  private final EmployeeService service = new EmployeeService();

  public EasyCrudBackendCoreDemo() {
    add(description); //hide-source

    EasyCrud<Employee, EmployeeFilter> crud = new EasyCrud<>(Employee.class, EmployeeFilter.class,
        new BackendCoreCrudServiceAdapter<>(service));
    crud.getGrid().hideColumns("id", "version");
    crud.getGrid().setColumnOrder("firstName", "lastName", "email", "hireDate", "active");
    crud.getEntityForm().setVisibleFields("firstName", "lastName", "email", "hireDate", "active");
    add(crud);
  }

  @Override
  protected void onDetach(DetachEvent detachEvent) {
    super.onDetach(detachEvent);
    service.close();
  }
}
