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

import java.io.Serializable;

/**
 * Handles an exception thrown by the {@link CrudService} of an {@link EasyCrud}.
 *
 * @param <T> the entity type
 * @see EasyCrud#setErrorHandler(CrudErrorHandler)
 */
@FunctionalInterface
public interface CrudErrorHandler<T> extends Serializable {

  /**
   * Called when a {@link CrudService} method throws.
   *
   * @param operation the operation that failed
   * @param bean the entity being saved or deleted, or {@code null} for {@link CrudOperation#FIND}
   *        and {@link CrudOperation#COUNT}
   * @param exception the exception thrown by the service
   */
  void onError(CrudOperation operation, T bean, Exception exception);
}
