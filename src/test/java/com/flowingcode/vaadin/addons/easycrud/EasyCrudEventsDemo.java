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
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@DemoSource
@PageTitle("Events")
@SuppressWarnings("serial")
@Route(value = "easy-crud/events", layout = EasyCrudDemoView.class)
public class EasyCrudEventsDemo extends Div {

  //#if vaadin eq 0
  private final Html description = new Html("""
      <div>Listeners run after the dialog or the delete confirmation. Save or delete a person to
      see a notification, and try to delete an active person: the delete listener cancels it.
      Check <b>Simulate service failure</b> and save or delete again to see the error handler,
      which keeps the dialog open so nothing typed is lost.</div>
      """);
  //#endif

  public EasyCrudEventsDemo() {
    add(description); //hide-source

    PersonService service = new PersonService();
    EasyCrud<Person, PersonFilter> crud = new EasyCrud<>(Person.class, PersonFilter.class, service);

    // Runs after the save, with the saved person and whether it was created or edited
    crud.addAfterSaveListener(e -> Notification.show(
        e.getBean().getFirstName() + (e.getMode() == CrudMode.CREATE ? " created" : " updated")));

    // Runs after the confirmation and before the delete, which it can cancel
    crud.addBeforeDeleteListener(e -> {
      if (Boolean.TRUE.equals(e.getBean().getActive())) {
        e.cancel();
        Notification.show("Active people cannot be deleted");
      }
    });

    crud.addAfterDeleteListener(e -> Notification.show(e.getBean().getFirstName() + " deleted"));

    // Replaces the default handler, which logs the exception and shows a generic message
    crud.setErrorHandler((operation, bean, exception) -> Notification
        .show("Could not " + operation.name().toLowerCase() + ": " + exception.getMessage())
        .addThemeVariants(NotificationVariant.LUMO_ERROR));

    Checkbox failing = new Checkbox("Simulate service failure");
    failing.addValueChangeListener(e -> service.setFailing(e.getValue()));
    crud.getToolbar().add(failing);

    add(crud);
  }
}
