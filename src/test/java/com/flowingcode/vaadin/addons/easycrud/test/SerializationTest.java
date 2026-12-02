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
package com.flowingcode.vaadin.addons.easycrud.test;

import com.flowingcode.vaadin.addons.easycrud.EasyCrud;
import com.flowingcode.vaadin.addons.easycrud.EasyCrudI18n;
import com.flowingcode.vaadin.addons.easycrud.Person;
import com.flowingcode.vaadin.addons.easycrud.PersonFilter;
import com.flowingcode.vaadin.addons.easycrud.PersonService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Locale;
import org.junit.Assert;
import org.junit.Test;

public class SerializationTest {

  private void testSerializationOf(Object obj) throws IOException, ClassNotFoundException {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
      oos.writeObject(obj);
    }
    try (ObjectInputStream in =
        new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray()))) {
      obj.getClass().cast(in.readObject());
    }
  }

  @Test
  public void testSerialization() throws ClassNotFoundException, IOException {
    try {
      // Easy Grid reads the locale of the current UI when it creates its columns
      UI ui = new UI();
      ui.setLocale(Locale.ENGLISH);
      UI.setCurrent(ui);
      testSerializationOf(new EasyCrud<>(Person.class, PersonFilter.class, new PersonService()));
    } catch (Exception e) {
      Assert.fail("Problem while testing serialization: " + e.getMessage());
    } finally {
      UI.setCurrent(null);
    }
  }

  @Test
  public void testSerializationOfConfiguredCrud() throws ClassNotFoundException, IOException {
    try {
      UI ui = new UI();
      ui.setLocale(Locale.ENGLISH);
      UI.setCurrent(ui);
      EasyCrud<Person, PersonFilter> crud =
          new EasyCrud<>(Person.class, PersonFilter.class, new PersonService());
      crud.setI18n(new EasyCrudI18n().setCreate("Nuevo"));
      crud.addBeforeSaveListener(e -> {});
      crud.addAfterDeleteListener(e -> {});
      crud.setErrorHandler((operation, bean, exception) -> {});
      crud.setSearchViewFactory((filterForm, grid, toolbar) -> new Div(filterForm, grid, toolbar));
      crud.setDialogFactory((entityForm, mode) -> new Dialog(entityForm));
      crud.openCreateDialog();
      testSerializationOf(crud);
    } catch (Exception e) {
      Assert.fail("Problem while testing serialization: " + e.getMessage());
    } finally {
      UI.setCurrent(null);
    }
  }
}
