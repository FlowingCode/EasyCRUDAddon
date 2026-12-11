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
import com.flowingcode.vaadin.addons.easyform.EasyForm.EasyFormI18n;
import com.flowingcode.vaadin.addons.easygrid.EasyGrid;
import com.flowingcode.vaadin.addons.easygrid.actions.EasyRowAction;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.HasEnabled;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.data.binder.BeanPropertySet;
import com.vaadin.flow.data.binder.Setter;
import com.vaadin.flow.data.provider.Query;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.function.ValueProvider;
import com.vaadin.flow.shared.Registration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.Getter;
import lombok.NonNull;
import org.slf4j.LoggerFactory;

/**
 * A CRUD view for a bean type, composed of a filter form over a dedicated filter type, a toolbar
 * with a New button, a grid of the matching entities with Edit and Delete row actions, and a
 * dialog with a form over the entity for creating and editing. All data access goes through a
 * {@link CrudService}, and every exception it throws reaches a {@link CrudErrorHandler}.
 *
 * <pre>{@code
 * EasyCrud<Person, PersonFilter> crud =
 *     new EasyCrud<>(Person.class, PersonFilter.class, personCrudService);
 * add(crud);
 * }</pre>
 *
 * <p>
 * The forms and the grid are exposed as they are, so they are configured through their own API:
 * see {@code getFilterForm()}, {@code getGrid()} and {@code getEntityForm()}. Their layout and
 * the entity dialog are replaced through {@link #setSearchViewFactory} and
 * {@link #setDialogFactory}.
 *
 * @param <T> the entity type, which must have an accessible no-args constructor for the New
 *        button to work
 * @param <F> the filter type, which must have an accessible no-args constructor
 */
@SuppressWarnings("serial")
public class EasyCrud<T, F> extends Composite<VerticalLayout>
    implements HasSize, HasStyle, HasEnabled {

  /** The entity type. */
  @Getter
  private final Class<T> beanType;

  /** The filter type. */
  @Getter
  private final Class<F> filterType;

  private final CrudService<T, F> service;

  /**
   * The form over the filter bean. Its save and cancel buttons are the Search and Clear actions of
   * this CRUD, and must not be replaced with {@code setSaveAction} or {@code setCancelAction}.
   */
  @Getter
  private final EasyForm<F> filterForm;

  /** The grid of the entities matching the current filter. */
  @Getter
  private final EasyGrid<T> grid;

  /**
   * The collapsible panel that holds the filter form while the filter area is collapsible, as set
   * with {@link #setFilterCollapsible}. It starts opened, its summary comes from
   * {@link EasyCrudI18n}, and it is configured through its own API, for example
   * {@code getFilterDetails().setOpened(false)} to start collapsed.
   */
  @Getter
  private final Details filterDetails;

  /** Whether the filter form is shown inside {@link #filterDetails}. */
  private boolean filterCollapsible;

  /** The layout between the filter form and the grid that holds the New button. */
  @Getter
  private final HorizontalLayout toolbar;

  /** The button that opens the entity dialog over a new bean. */
  @Getter
  private final Button createButton;

  /**
   * The form over the entity, shown inside the entity dialog. Its save and cancel actions belong
   * to this CRUD, and must not be replaced with {@code setSaveAction} or {@code setCancelAction}.
   */
  @Getter
  private final EasyForm<T> entityForm;

  /**
   * The row action that opens the entity dialog over the row. Its text from {@link EasyCrudI18n} is
   * its label and tooltip, and the inline button shows only the icon, as set with
   * {@code iconOnly}. Remove it with {@code getEditAction().remove()}.
   */
  @Getter
  private final EasyRowAction<T> editAction;

  /**
   * The row action that deletes the row after a confirmation. Its text from {@link EasyCrudI18n} is
   * its label and tooltip, and the inline button shows only the icon, as set with
   * {@code iconOnly}. Its confirmation is set with {@link #setDeleteConfirmation}, and the
   * action is removed with {@code getDeleteAction().remove()}.
   */
  @Getter
  private final EasyRowAction<T> deleteAction;

  /** The filter the grid is currently showing results for. Never {@code null}. */
  private F filter;

  /** The entity dialog while it is open, otherwise {@code null}. */
  private Dialog dialog;

  /** The operation the entity dialog is open for, otherwise {@code null}. */
  private CrudMode mode;

  /** The listener that cancels the entity dialog when it closes, while the dialog is open. */
  private Registration dialogCloseRegistration;

  /**
   * The property values of the entity when the dialog opened, restored when a save is cancelled
   * or fails, since the entity form writes into the entity before saving. {@code null} while the
   * dialog is closed.
   */
  private HashMap<String, Object> entitySnapshot;

  private CrudErrorHandler<T> errorHandler = this::showError;

  private final DialogFactory<T> defaultDialogFactory = this::createDefaultDialog;

  private DialogFactory<T> dialogFactory = defaultDialogFactory;

  private SearchViewFactory<T, F> searchViewFactory = this::createDefaultSearchView;

  private static final EasyCrudI18n DEFAULT_I18N = new EasyCrudI18n();

  private EasyCrudI18n i18n = new EasyCrudI18n();

  /** The title of the custom delete confirmation, or {@code null} for no heading. */
  private String deleteConfirmationTitle;

  /**
   * The message of the custom delete confirmation, or {@code null} while the default one from
   * {@link EasyCrudI18n} is in use.
   */
  private ValueProvider<T, String> deleteConfirmationMessage;

  /**
   * Creates a CRUD view for the given entity and filter types.
   *
   * @param beanType the entity type, not {@code null}
   * @param filterType the filter type, not {@code null}; must have an accessible no-args
   *        constructor
   * @param service the data layer, not {@code null}
   * @throws NullPointerException if any argument is {@code null}
   * @throws IllegalArgumentException if the filter type cannot be instantiated
   */
  public EasyCrud(@NonNull Class<T> beanType, @NonNull Class<F> filterType,
      @NonNull CrudService<T, F> service) {
    this.beanType = beanType;
    this.filterType = filterType;
    this.service = service;

    filter = createFilter();
    filterForm = new EasyForm<>(filterType);
    filterForm.setComponentFactory(Boolean.class, this::createBooleanFilter);
    // the form writes into its own bean, never into the filter the service gets
    filterForm.readBean(createFilter());
    filterForm.setSaveAction(this::applyFilter);
    filterForm.setCancelAction(this::clearFilter);

    filterDetails = new Details();
    filterDetails.setOpened(true);
    filterDetails.setWidthFull();

    createButton = new Button(VaadinIcon.PLUS.create(), e -> openCreateDialog());
    createButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    toolbar = new HorizontalLayout(createButton);

    grid = new EasyGrid<>(beanType);
    grid.setItems(this::find, query -> count());
    // the label names the action in the dropdown and context menu styles, and for screen readers
    editAction = grid.addRowAction(VaadinIcon.EDIT, this::openEditDialog).iconOnly(true);
    deleteAction = grid.addRowAction(VaadinIcon.TRASH, this::delete).iconOnly(true);
    applyDeleteConfirmation();

    entityForm = new EasyForm<>(beanType);
    entityForm.setSaveAction(this::doSave);
    entityForm.setCancelAction(this::closeDialog);

    applyI18n();
    getContent().setPadding(false);
    getContent().setSpacing(false);
    layOut();
  }

  /**
   * Sets the user-visible texts. A delete confirmation set with {@link #setDeleteConfirmation} is
   * kept, whether it was set before or after, and gets the new button texts. Changes made to the
   * object afterwards are applied by calling this method again.
   *
   * @param i18n the texts, not {@code null}
   * @return this, for method chaining
   */
  public EasyCrud<T, F> setI18n(@NonNull EasyCrudI18n i18n) {
    this.i18n = i18n;
    applyI18n();
    return this;
  }

  /**
   * Applies the values of the filter form and shows the matching entities, as the Search button
   * does. Nothing happens if the filter form does not validate.
   */
  public void search() {
    filterForm.getValidBean().ifPresent(this::applyFilter);
  }

  /**
   * Fetches the entities again from the service, keeping the current filter, page and sort order.
   */
  public void refresh() {
    grid.getLazyDataView().refreshAll();
  }

  /**
   * Opens the entity dialog over a new instance of the entity type, as the New button does. A
   * dialog that is already open is closed first, discarding its changes.
   *
   * @throws IllegalStateException if the entity type cannot be instantiated
   */
  public void openCreateDialog() {
    openDialog(createBean(), CrudMode.CREATE);
  }

  /**
   * Opens the entity dialog over the given entity. The entity is not modified until the dialog is
   * saved and the form validates, and its previous values are restored if the save is then
   * cancelled or fails. A dialog that is already open is closed first, discarding its changes.
   *
   * @param bean the entity to edit, not {@code null}
   * @throws NullPointerException if {@code bean} is {@code null}
   */
  public void openEditDialog(@NonNull T bean) {
    openDialog(bean, CrudMode.EDIT);
  }

  /** Closes the entity dialog without saving. Does nothing if the dialog is not open. */
  public void closeDialog() {
    if (dialog != null) {
      Dialog closing = dialog;
      dialog = null;
      mode = null;
      dialogCloseRegistration.remove();
      dialogCloseRegistration = null;
      entitySnapshot = null;
      closing.close();
      // the form goes into the next dialog, wherever the factory put it in this one
      entityForm.getElement().removeFromParent();
    }
  }

  /**
   * Saves the entity of the open dialog, as its Save button does: validates the entity form and,
   * when it is valid, fires a {@link BeforeSaveEvent}, calls {@link CrudService#save}, closes the
   * dialog, refreshes and fires an {@link AfterSaveEvent}. Does nothing when the dialog is not open
   * or the form does not validate.
   */
  public void save() {
    if (dialog != null) {
      entityForm.getValidBean().ifPresent(this::doSave);
    }
  }

  /**
   * Adds a listener called after the entity form validates and before the entity is saved. The
   * event carries the entity with the values of the form. The listener can cancel the save, which
   * restores the previous values of the entity and leaves the dialog open.
   *
   * @param listener the listener, not {@code null}
   * @return a registration for removing the listener
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public Registration addBeforeSaveListener(
      @NonNull ComponentEventListener<BeforeSaveEvent<T, F>> listener) {
    return addListener(BeforeSaveEvent.class, (ComponentEventListener) listener);
  }

  /**
   * Adds a listener called after an entity is saved.
   *
   * @param listener the listener, not {@code null}
   * @return a registration for removing the listener
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public Registration addAfterSaveListener(
      @NonNull ComponentEventListener<AfterSaveEvent<T, F>> listener) {
    return addListener(AfterSaveEvent.class, (ComponentEventListener) listener);
  }

  /**
   * Adds a listener called after a deletion is confirmed and before the entity is deleted. The
   * listener can cancel the deletion.
   *
   * @param listener the listener, not {@code null}
   * @return a registration for removing the listener
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public Registration addBeforeDeleteListener(
      @NonNull ComponentEventListener<BeforeDeleteEvent<T, F>> listener) {
    return addListener(BeforeDeleteEvent.class, (ComponentEventListener) listener);
  }

  /**
   * Adds a listener called after an entity is deleted.
   *
   * @param listener the listener, not {@code null}
   * @return a registration for removing the listener
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public Registration addAfterDeleteListener(
      @NonNull ComponentEventListener<AfterDeleteEvent<T, F>> listener) {
    return addListener(AfterDeleteEvent.class, (ComponentEventListener) listener);
  }

  /**
   * Sets the handler of the exceptions thrown by the {@link CrudService}. The default one logs the
   * exception and shows the error message of {@link EasyCrudI18n}. When saving fails, the dialog
   * stays open so that the input is not lost.
   *
   * @param errorHandler the handler, not {@code null}
   * @return this, for method chaining
   */
  public EasyCrud<T, F> setErrorHandler(@NonNull CrudErrorHandler<T> errorHandler) {
    this.errorHandler = errorHandler;
    return this;
  }

  /**
   * Sets the factory of the entity dialog, which is called every time the dialog opens. The
   * default dialog holds the entity form under a title from {@link EasyCrudI18n}.
   *
   * @param dialogFactory the factory, not {@code null}
   * @return this, for method chaining
   */
  public EasyCrud<T, F> setDialogFactory(@NonNull DialogFactory<T> dialogFactory) {
    this.dialogFactory = dialogFactory;
    return this;
  }

  /**
   * Sets the confirmation shown before deleting, replacing the default one from
   * {@link EasyCrudI18n}. Its buttons keep the texts from {@link EasyCrudI18n}, and later calls to
   * {@link #setI18n} keep it. A confirmation set directly on {@code getDeleteAction()} is
   * replaced by the next call to {@link #setI18n}.
   *
   * @param title the title, or {@code null} for a dialog without a heading
   * @param messageProvider the message for the entity about to be deleted, not {@code null}
   * @return this, for method chaining
   */
  public EasyCrud<T, F> setDeleteConfirmation(String title,
      @NonNull ValueProvider<T, String> messageProvider) {
    deleteConfirmationTitle = title;
    deleteConfirmationMessage = messageProvider;
    applyDeleteConfirmation();
    return this;
  }

  /**
   * Sets the factory that lays out the filter form, the toolbar and the grid, and applies it at
   * once. The default layout puts the toolbar at the end of the button bar of the filter form,
   * above the grid. When the filter form is collapsible, the toolbar is between the collapsible
   * panel and the grid instead, so that it is shown while the filters are collapsed.
   *
   * @param searchViewFactory the factory, not {@code null}
   * @return this, for method chaining
   * @throws NullPointerException if the factory returns {@code null}
   */
  public EasyCrud<T, F> setSearchViewFactory(
      @NonNull SearchViewFactory<T, F> searchViewFactory) {
    this.searchViewFactory = searchViewFactory;
    layOut();
    return this;
  }

  /**
   * Sets whether the filter form can be collapsed. When it can, the filter form is shown inside
   * {@link #getFilterDetails()}, a collapsible panel with a summary from {@link EasyCrudI18n} that
   * takes the place of the filter form in the layout of the {@link SearchViewFactory}. The panel
   * starts opened and keeps its opened state when this is turned off and on again. By default the
   * filter form cannot be collapsed.
   *
   * @param filterCollapsible {@code true} to make the filter form collapsible
   * @return this, for method chaining
   */
  public EasyCrud<T, F> setFilterCollapsible(boolean filterCollapsible) {
    this.filterCollapsible = filterCollapsible;
    layOut();
    return this;
  }

  /**
   * Returns whether the filter form can be collapsed.
   *
   * @return {@code true} if the filter form is shown inside {@link #getFilterDetails()}
   * @see #setFilterCollapsible(boolean)
   */
  public boolean isFilterCollapsible() {
    return filterCollapsible;
  }

  private void openDialog(T bean, CrudMode mode) {
    closeDialog();
    entityForm.readBean(bean);
    // the state is set only once there is a dialog, so a failing factory leaves none behind
    Dialog created = Objects.requireNonNull(dialogFactory.createDialog(entityForm, mode),
        "The dialog factory returned null");
    entitySnapshot = readProperties(beanType, bean);
    this.mode = mode;
    dialog = created;
    // closing with Esc or by clicking outside cancels the dialog
    dialogCloseRegistration = dialog.addOpenedChangeListener(e -> {
      if (!e.isOpened() && e.getSource() == dialog) {
        closeDialog();
      }
    });
    dialog.open();
  }

  private Dialog createDefaultDialog(EasyForm<T> entityForm, CrudMode mode) {
    Dialog dialog = new Dialog(entityForm);
    dialog.setHeaderTitle(dialogTitle(mode));
    return dialog;
  }

  private Component createDefaultSearchView(EasyForm<F> filterForm, EasyGrid<T> grid,
      Component toolbar) {
    Component filter;
    if (filterCollapsible) {
      // the toolbar stays out of the collapsible panel, so that it is shown while the filters are
      // collapsed, and close to it, since the panel already has space below
      VerticalLayout header = new VerticalLayout(filterForm, toolbar);
      header.setPadding(false);
      header.setSpacing(false);
      filter = header;
    } else {
      filterForm.addToButtonBarEnd(toolbar);
      filter = filterForm;
    }
    VerticalLayout layout = new VerticalLayout(filter, grid);
    layout.setPadding(false);
    return layout;
  }

  private void layOut() {
    // a part the new factory leaves out must not stay in the previous layout
    if (toolbar.getParent().equals(filterForm.getSaveButton().getParent())) {
      filterForm.removeFromButtonBar(toolbar);
    }
    // the slot of the button bar must not follow the toolbar into another layout
    toolbar.getElement().removeAttribute("slot");
    filterForm.getElement().removeFromParent();
    filterDetails.getElement().removeFromParent();
    toolbar.getElement().removeFromParent();
    grid.getElement().removeFromParent();
    Component searchView = Objects.requireNonNull(
        searchViewFactory.createSearchView(filterForm, grid, toolbar),
        "The search view factory returned null");
    getContent().removeAll();
    getContent().add(searchView);
    if (filterCollapsible) {
      wrapFilterForm();
    }
  }

  /** Puts the filter details where the search view placed the filter form, holding the form. */
  private void wrapFilterForm() {
    Element form = filterForm.getElement();
    Element parent = form.getParent();
    if (parent != null) {
      parent.insertChild(parent.indexOfChild(form), filterDetails.getElement());
      filterDetails.add(filterForm);
    }
  }

  private String dialogTitle(CrudMode mode) {
    return mode == CrudMode.CREATE ? i18n.getCreateDialogTitle() : i18n.getEditDialogTitle();
  }

  private void applyI18n() {
    filterForm.setI18n(new EasyFormI18n().setSave(i18n.getSearch()).setCancel(i18n.getClear()));
    filterDetails.setSummaryText(i18n.getFilters());
    createButton.setText(i18n.getCreate());
    editAction.label(i18n.getEdit()).tooltip(i18n.getEdit());
    deleteAction.label(i18n.getDelete()).tooltip(i18n.getDelete());
    applyDeleteConfirmation();
    filterForm.getFields().stream()
        .map(EasyForm.Field::getComponent)
        .filter(BooleanFilter.class::isInstance)
        .forEach(component -> ((BooleanFilter) component).setI18n(i18n));
    // a dialog from a custom factory has its own title
    if (dialog != null && dialogFactory == defaultDialogFactory) {
      dialog.setHeaderTitle(dialogTitle(mode));
    }
  }

  private void applyDeleteConfirmation() {
    // a confirmation button needs a text, so null falls back to the default
    String confirm = Objects.requireNonNullElse(i18n.getDeleteConfirmationConfirm(),
        DEFAULT_I18N.getDeleteConfirmationConfirm());
    String cancel = Objects.requireNonNullElse(i18n.getDeleteConfirmationCancel(),
        DEFAULT_I18N.getDeleteConfirmationCancel());
    if (deleteConfirmationMessage != null) {
      deleteAction.withConfirmation(deleteConfirmationTitle, deleteConfirmationMessage, confirm,
          cancel);
    } else {
      deleteAction.withConfirmation(i18n.getDeleteConfirmationTitle(),
          i18n.getDeleteConfirmationMessage(), confirm, cancel);
    }
  }

  private Select<Boolean> createBooleanFilter() {
    BooleanFilter select = new BooleanFilter();
    select.setI18n(i18n);
    return select;
  }

  /**
   * The default component of a {@code Boolean} filter property: a select with an empty option, so
   * that the filter can be left unset.
   */
  private static final class BooleanFilter extends Select<Boolean> {

    BooleanFilter() {
      setItems(Boolean.TRUE, Boolean.FALSE);
      setEmptySelectionAllowed(true);
    }

    void setI18n(EasyCrudI18n i18n) {
      String any = i18n.getAny();
      String yes = i18n.getYes();
      String no = i18n.getNo();
      setEmptySelectionCaption(any);
      // the select also asks for the label of the empty value
      setItemLabelGenerator(value -> value == null ? any : value ? yes : no);
    }
  }

  private Stream<T> find(Query<T, Void> query) {
    try {
      return service.find(filter, query.getOffset(), query.getLimit(), query.getSortOrders())
          .stream();
    } catch (RuntimeException e) {
      errorHandler.onError(CrudOperation.FIND, null, e);
      return Stream.empty();
    }
  }

  private int count() {
    try {
      return service.count(filter);
    } catch (RuntimeException e) {
      errorHandler.onError(CrudOperation.COUNT, null, e);
      return 0;
    }
  }

  private void doSave(T bean) {
    // a listener may close or reopen the dialog, which replaces both
    CrudMode mode = this.mode;
    Map<String, Object> snapshot = entitySnapshot;
    BeforeSaveEvent<T, F> before = new BeforeSaveEvent<>(this, bean, mode);
    fireEvent(before);
    if (before.isCancelled()) {
      restoreProperties(beanType, bean, snapshot);
      return;
    }
    T saved;
    try {
      saved = service.save(bean);
    } catch (RuntimeException e) {
      errorHandler.onError(CrudOperation.SAVE, bean, e);
      restoreProperties(beanType, bean, snapshot);
      return;
    }
    closeDialog();
    refresh();
    fireEvent(new AfterSaveEvent<>(this, saved, mode));
  }

  private void delete(T bean) {
    BeforeDeleteEvent<T, F> before = new BeforeDeleteEvent<>(this, bean);
    fireEvent(before);
    if (before.isCancelled()) {
      return;
    }
    try {
      service.delete(bean);
    } catch (RuntimeException e) {
      errorHandler.onError(CrudOperation.DELETE, bean, e);
      return;
    }
    refresh();
    fireEvent(new AfterDeleteEvent<>(this, bean));
  }

  private void showError(CrudOperation operation, T bean, Exception exception) {
    LoggerFactory.getLogger(EasyCrud.class).error("Error during {}", operation, exception);
    Notification.show(i18n.getErrorMessage())
        .addThemeVariants(NotificationVariant.LUMO_ERROR);
  }

  private void applyFilter(F formBean) {
    // the form keeps writing into its bean, so the service gets a copy that does not change
    F copy = createFilter();
    restoreProperties(filterType, copy, readProperties(filterType, formBean));
    filter = copy;
    refresh();
  }

  /** Returns the values of the writable properties of a bean, by property name. */
  private static <B> HashMap<String, Object> readProperties(Class<B> type, B bean) {
    HashMap<String, Object> values = new HashMap<>();
    BeanPropertySet.get(type).getProperties()
        .filter(property -> property.getSetter().isPresent())
        .forEach(property -> values.put(property.getName(), property.getGetter().apply(bean)));
    return values;
  }

  /**
   * Sets the properties of a bean to values returned by {@link #readProperties}. Does nothing when
   * there are no values.
   */
  @SuppressWarnings("unchecked")
  private static <B> void restoreProperties(Class<B> type, B bean, Map<String, Object> values) {
    if (values == null) {
      return;
    }
    BeanPropertySet.get(type).getProperties()
        .filter(property -> values.containsKey(property.getName()))
        .forEach(property -> property.getSetter()
            .map(setter -> (Setter<B, Object>) setter)
            .ifPresent(setter -> setter.accept(bean, values.get(property.getName()))));
  }

  private void clearFilter() {
    filter = createFilter();
    filterForm.readBean(createFilter());
    refresh();
  }

  private F createFilter() {
    try {
      return filterType.getDeclaredConstructor().newInstance();
    } catch (ReflectiveOperationException e) {
      throw new IllegalArgumentException("Cannot instantiate " + filterType.getName(), e);
    }
  }

  private T createBean() {
    try {
      return beanType.getDeclaredConstructor().newInstance();
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("Cannot instantiate " + beanType.getName(), e);
    }
  }
}
