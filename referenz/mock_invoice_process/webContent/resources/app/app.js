/*
 * Script of the page frame (app-page.xhtml), place: webContent/resources/app/app.js.
 *
 * 1. Leave warning (ui:param leaveWarning="true"): the back arrow asks only if an input of the form was changed,
 *    otherwise it leaves at once. Changes in the leave confirmation itself and in fields inside an element with
 *    the class app-no-dirty (pure operating fields, e.g. a row selection) do not count.
 *    The browser's own back button is not overridden.
 * 2. Toasts: closeToast(button) hides the toast of the button.
 * 3. --app-header-height: height of the sticky header, used by app.css for the sticky aside and the scroll padding.
 * 4. Optional (project Rechnungseingang): dim the PDF preview in the dark mode, choice kept per browser.
 * 5. pageLayout="split": fold the aside away to the right (class app-aside-collapsed on the body, so it survives
 *    update="@form"); choice kept per browser. collapseAside() folds it, e.g. when the document is opened in a
 *    new tab.
 * 6. Panels with the class app-open-on-error (p:panel toggleable): opened after a request when they contain an input
 *    with a validation error. PrimeFaces keeps the folded state of a panel in a hidden field and decodes it on every
 *    request, so a server-side collapsed="#{...}" is no longer evaluated after the first request (added 30.11.2026).
 * 7. Enter in a single-line input never submits the form by itself (added 07.12.2026). Without p:defaultCommand the
 *    browser "clicks" the first submit button of the form (implicit submission), e.g. the confirm button of a hidden
 *    popup ("Ablehnen"), and the page jumps to its required fields. A p:defaultCommand still works: it handles the key
 *    on the form, before this listener on the document. Textareas keep their line break.
 */
var mockAppPage = (function () {
  var dirty = false;

  function markDirty(event) {
    var target = event.target;
    if (!target || !target.form || jQuery(target).closest('.ui-confirm-dialog, .app-no-dirty').length) {
      return;
    }
    dirty = true;
  }

  function updateHeaderHeight() {
    var header = document.querySelector('.app-page-header');
    if (header) {
      document.documentElement.style.setProperty('--app-header-height', header.offsetHeight + 'px');
    }
  }

  var PDF_DIM_KEY = 'app.pdfDimmed';
  var ASIDE_KEY = 'app.asideCollapsed';

  function readFlag(key) {
    try {
      return window.localStorage.getItem(key) === '1';
    } catch (e) {
      return false;
    }
  }

  function storeFlag(key, on) {
    try {
      window.localStorage.setItem(key, on ? '1' : '0');
    } catch (e) {
      /* Storage blocked (e.g. private window): the toggle still works, only without remembering */
    }
  }

  function setAsideCollapsed(on) {
    document.body.classList.toggle('app-aside-collapsed', on);
  }

  function setPdfDim(on) {
    document.body.classList.toggle('app-pdf-dimmed', on);
  }



  /* Opens folded panels marked app-open-on-error that contain an invalid input or an error message */
  function openPanelsWithErrors() {
    var opened = false;
    jQuery('.app-open-on-error.ui-panel').each(function () {
      var panel = jQuery(this);
      var content = panel.children('.ui-panel-content');
      if (content.is(':visible') || !panel.find('.ui-state-error, .ui-message-error').length) {
        return;
      }
      var widget = PrimeFaces.getWidgetById ? PrimeFaces.getWidgetById(this.id) : null;
      if (widget && widget.expand) {
        widget.expand();
        opened = true;
      }
    });
    /* p:focus ran while the field was hidden: focus the first invalid input again once the panel is open */
    if (opened) {
      window.setTimeout(function () {
        jQuery('form').find('input.ui-state-error, textarea.ui-state-error, .ui-state-error input')
          .filter(':visible').first().trigger('focus');
      }, 400);
    }
  }

  /* Stops the implicit submission of the form by Enter in a single-line input (see 7.) */
  function blockImplicitSubmit(event) {
    var target = event.target;
    if (event.key !== 'Enter' || event.defaultPrevented || event.isComposing
        || !target || target.tagName !== 'INPUT' || !target.form) {
      return;
    }
    var type = (target.type || '').toLowerCase();
    if (type === 'submit' || type === 'button' || type === 'image' || type === 'reset' || type === 'file') {
      return;
    }
    event.preventDefault();
  }

  document.addEventListener('keydown', blockImplicitSubmit);

  document.addEventListener('DOMContentLoaded', function () {
    /* PrimeFaces triggers change events of its widgets through jQuery, so listen through jQuery as well */
    jQuery(document).on('input change', 'input, select, textarea', markDirty);
    setPdfDim(readFlag(PDF_DIM_KEY));
    setAsideCollapsed(readFlag(ASIDE_KEY));
    updateHeaderHeight();
    jQuery(window).on('resize', updateHeaderHeight);
    jQuery(document).on('pfAjaxComplete', updateHeaderHeight);
    openPanelsWithErrors();
    jQuery(document).on('pfAjaxComplete', openPanelsWithErrors);
  });

  return {
    isDirty: function () {
      return dirty;
    },

    /* Back arrow with leave warning: confirmation only with unsaved changes (frame: appLeaveConfirm, appLeave) */
    leave: function () {
      if (dirty) {
        PF('appLeaveConfirm').show();
      } else {
        appLeave();
      }
    },

    closeToast: function (button) {
      var toast = button.closest('.app-toast');
      if (toast) {
        toast.style.display = 'none';
      }
    },

    /* Fold the aside away, e.g. when its document is opened in a new tab (onclick of the link) */
    collapseAside: function () {
      setAsideCollapsed(true);
      storeFlag(ASIDE_KEY, true);
    },

    toggleAside: function () {
      var on = !document.body.classList.contains('app-aside-collapsed');
      setAsideCollapsed(on);
      storeFlag(ASIDE_KEY, on);
    },

    togglePdfDim: function () {
      var on = !document.body.classList.contains('app-pdf-dimmed');
      setPdfDim(on);
      storeFlag(PDF_DIM_KEY, on);
    }
  };
})();
