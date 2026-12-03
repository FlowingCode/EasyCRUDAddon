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

import com.flowingcode.backendcore.model.filter.Attribute;
import com.flowingcode.backendcore.model.filter.BaseFilter;
import com.flowingcode.backendcore.model.filter.From;
import com.flowingcode.backendcore.model.filter.Like;
import com.flowingcode.backendcore.model.filter.To;
import java.io.Serializable;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * The filter of the BackendCore demo. The annotations tell BackendCore how each property becomes a
 * query condition, and a {@code null} property adds no condition.
 */
@Getter
@Setter
@SuppressWarnings("serial")
public class EmployeeFilter extends BaseFilter implements Serializable {

  @Attribute("firstName")
  @Like(ignoreCase = true)
  private String firstName;

  @Attribute("lastName")
  @Like(ignoreCase = true)
  private String lastName;

  @Attribute("hireDate")
  @From
  private LocalDate hiredFrom;

  @Attribute("hireDate")
  @To
  private LocalDate hiredTo;

  @Attribute("active")
  private Boolean active;
}
