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
import lombok.Getter;

/**
 * The user-visible texts of an {@link EasyCrud}, following the Vaadin i18n convention. Changes are
 * applied when the object is passed to {@link EasyCrud#setI18n}.
 */
@Getter
@SuppressWarnings("serial")
public class EasyCrudI18n implements Serializable {

  /** The text of the button that applies the filter. */
  private String search = "Search";

  /** The text of the button that clears the filter. */
  private String clear = "Clear";

  /** The summary of the collapsible filter area. */
  private String filters = "Filters";

  /** The text of the button that opens the dialog over a new entity. */
  private String create = "New";

  /** The label and tooltip of the row action that edits the row. */
  private String edit = "Edit";

  /** The label and tooltip of the row action that deletes the row. */
  private String delete = "Delete";

  /** The option of a {@code Boolean} filter that does not filter. */
  private String any = "Any";

  /** The option of a {@code Boolean} filter that matches {@code true}. */
  private String yes = "Yes";

  /** The option of a {@code Boolean} filter that matches {@code false}. */
  private String no = "No";

  /** The title of the dialog over a new entity. */
  private String createDialogTitle = "New";

  /** The title of the dialog over an existing entity. */
  private String editDialogTitle = "Edit";

  /** The title of the default delete confirmation. */
  private String deleteConfirmationTitle = "Confirm deletion";

  /** The message of the default delete confirmation. */
  private String deleteConfirmationMessage = "Are you sure you want to delete this record?";

  /** The text of the button that confirms the deletion in the delete confirmation. */
  private String deleteConfirmationConfirm = "Delete";

  /** The text of the button that cancels the deletion in the delete confirmation. */
  private String deleteConfirmationCancel = "Cancel";

  /** The message that the default error handler shows when an operation fails. */
  private String errorMessage = "The operation could not be completed.";

  /**
   * Sets the text of the button that applies the filter.
   *
   * @param search the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setSearch(String search) {
    this.search = search;
    return this;
  }

  /**
   * Sets the text of the button that clears the filter.
   *
   * @param clear the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setClear(String clear) {
    this.clear = clear;
    return this;
  }

  /**
   * Sets the summary of the collapsible filter area.
   *
   * @param filters the text to use
   * @return this, for method chaining
   * @see EasyCrud#setFilterCollapsible(boolean)
   */
  public EasyCrudI18n setFilters(String filters) {
    this.filters = filters;
    return this;
  }

  /**
   * Sets the text of the button that opens the dialog over a new entity.
   *
   * @param create the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setCreate(String create) {
    this.create = create;
    return this;
  }

  /**
   * Sets the label and tooltip of the row action that edits the row.
   *
   * @param edit the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setEdit(String edit) {
    this.edit = edit;
    return this;
  }

  /**
   * Sets the label and tooltip of the row action that deletes the row.
   *
   * @param delete the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setDelete(String delete) {
    this.delete = delete;
    return this;
  }

  /**
   * Sets the option of a {@code Boolean} filter that does not filter.
   *
   * @param any the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setAny(String any) {
    this.any = any;
    return this;
  }

  /**
   * Sets the option of a {@code Boolean} filter that matches {@code true}.
   *
   * @param yes the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setYes(String yes) {
    this.yes = yes;
    return this;
  }

  /**
   * Sets the option of a {@code Boolean} filter that matches {@code false}.
   *
   * @param no the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setNo(String no) {
    this.no = no;
    return this;
  }

  /**
   * Sets the title of the dialog over a new entity.
   *
   * @param createDialogTitle the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setCreateDialogTitle(String createDialogTitle) {
    this.createDialogTitle = createDialogTitle;
    return this;
  }

  /**
   * Sets the title of the dialog over an existing entity.
   *
   * @param editDialogTitle the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setEditDialogTitle(String editDialogTitle) {
    this.editDialogTitle = editDialogTitle;
    return this;
  }

  /**
   * Sets the title of the default delete confirmation. A confirmation set with
   * {@link EasyCrud#setDeleteConfirmation} replaces the default one and is not affected.
   *
   * @param deleteConfirmationTitle the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setDeleteConfirmationTitle(String deleteConfirmationTitle) {
    this.deleteConfirmationTitle = deleteConfirmationTitle;
    return this;
  }

  /**
   * Sets the message of the default delete confirmation. A confirmation set with
   * {@link EasyCrud#setDeleteConfirmation} replaces the default one and is not affected.
   *
   * @param deleteConfirmationMessage the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setDeleteConfirmationMessage(String deleteConfirmationMessage) {
    this.deleteConfirmationMessage = deleteConfirmationMessage;
    return this;
  }

  /**
   * Sets the text of the button that confirms the deletion in the delete confirmation, the
   * default one or one set with {@link EasyCrud#setDeleteConfirmation}.
   *
   * @param deleteConfirmationConfirm the text to use, or {@code null} for the default
   * @return this, for method chaining
   */
  public EasyCrudI18n setDeleteConfirmationConfirm(String deleteConfirmationConfirm) {
    this.deleteConfirmationConfirm = deleteConfirmationConfirm;
    return this;
  }

  /**
   * Sets the text of the button that cancels the deletion in the delete confirmation, the
   * default one or one set with {@link EasyCrud#setDeleteConfirmation}.
   *
   * @param deleteConfirmationCancel the text to use, or {@code null} for the default
   * @return this, for method chaining
   */
  public EasyCrudI18n setDeleteConfirmationCancel(String deleteConfirmationCancel) {
    this.deleteConfirmationCancel = deleteConfirmationCancel;
    return this;
  }

  /**
   * Sets the message that the default error handler shows when an operation fails. A handler set
   * with {@link EasyCrud#setErrorHandler} shows its own messages.
   *
   * @param errorMessage the text to use
   * @return this, for method chaining
   */
  public EasyCrudI18n setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
    return this;
  }
}
