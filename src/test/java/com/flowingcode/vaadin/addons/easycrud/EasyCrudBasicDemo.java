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
@PageTitle("Basic")
@SuppressWarnings("serial")
@Route(value = "easy-crud/basic", layout = EasyCrudDemoView.class)
public class EasyCrudBasicDemo extends Div {

  //#if vaadin eq 0
  private final Html description = new Html("""
      <div>A CRUD over <code>Person</code> built from one constructor call: the filter form comes
      from <code>PersonFilter</code> and the grid from <code>Person</code>.
      Type in the filters and press <b>Search</b>, press <b>Clear</b> to show everyone again, and
      click a column header to sort. Press <b>New</b> to add a person, and use the pencil and
      trash icons of a row to edit or delete it.</div>
      """);
  //#endif

  public EasyCrudBasicDemo() {
    add(description); //hide-source

    // A filter form over PersonFilter and a grid of Person, both derived from the classes
    EasyCrud<Person, PersonFilter> crud =
        new EasyCrud<>(Person.class, PersonFilter.class, new PersonService());
    add(crud);
  }
}
