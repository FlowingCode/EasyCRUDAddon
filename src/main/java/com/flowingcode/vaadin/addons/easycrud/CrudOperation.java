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

/** The {@link CrudService} operation during which an error occurred. */
public enum CrudOperation {

  /** Fetching a page of entities with {@link CrudService#find}. */
  FIND,

  /** Counting the entities with {@link CrudService#count}. */
  COUNT,

  /** Saving an entity with {@link CrudService#save}. */
  SAVE,

  /** Deleting an entity with {@link CrudService#delete}. */
  DELETE
}
