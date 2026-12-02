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

import com.vaadin.flow.component.ComponentEvent;
import lombok.Getter;

/**
 * Fired by an {@link EasyCrud} after {@link CrudService#save} returns, with the instance it
 * returned.
 *
 * @param <T> the entity type
 * @param <F> the filter type
 */
@Getter
@SuppressWarnings("serial")
public class AfterSaveEvent<T, F> extends ComponentEvent<EasyCrud<T, F>> {

  /** The saved entity. */
  private final T bean;

  /** Whether the bean is being created or updated. */
  private final CrudMode mode;

  /**
   * Creates the event.
   *
   * @param source the CRUD firing the event
   * @param bean the saved entity
   * @param mode whether the bean is being created or updated
   */
  public AfterSaveEvent(EasyCrud<T, F> source, T bean, CrudMode mode) {
    super(source, false);
    this.bean = bean;
    this.mode = mode;
  }
}
