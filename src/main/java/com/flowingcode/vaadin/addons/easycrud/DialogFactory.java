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
import com.vaadin.flow.component.dialog.Dialog;
import java.io.Serializable;

/**
 * Creates the dialog that shows the entity form of an {@link EasyCrud}. It is called every time the
 * dialog opens.
 *
 * <p>
 * The factory is responsible for the dialog only: the save and cancel actions of the form still
 * belong to the CRUD, so a Save button added by the factory must call {@link EasyCrud#save()}.
 *
 * @param <T> the entity type
 * @see EasyCrud#setDialogFactory(DialogFactory)
 */
@FunctionalInterface
public interface DialogFactory<T> extends Serializable {

  /**
   * Creates a dialog that contains the given form. The dialog is opened by the CRUD.
   *
   * @param entityForm the entity form, already holding the bean to show
   * @param mode whether the dialog is for a new entity or an existing one
   * @return the dialog, not {@code null}
   */
  Dialog createDialog(EasyForm<T> entityForm, CrudMode mode);
}
