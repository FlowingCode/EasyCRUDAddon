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
 * Fired by an {@link EasyCrud} after the deletion is confirmed and before
 * {@link CrudService#delete} is called. Calling {@link #cancel()} stops the operation.
 *
 * @param <T> the entity type
 * @param <F> the filter type
 */
@Getter
@SuppressWarnings("serial")
public class BeforeDeleteEvent<T, F> extends ComponentEvent<EasyCrud<T, F>> {

  /** The entity about to be deleted. */
  private final T bean;

  /** Whether {@link #cancel()} was called. */
  private boolean cancelled;

  /**
   * Creates the event.
   *
   * @param source the CRUD firing the event
   * @param bean the entity about to be deleted
   */
  public BeforeDeleteEvent(EasyCrud<T, F> source, T bean) {
    super(source, false);
    this.bean = bean;
  }

  /** Stops the operation. The entity is not deleted. */
  public void cancel() {
    cancelled = true;
  }
}
