$(document).ready(function() {
  var $input = $('#pickup');
  var $inputWrapper = $input.closest('.input-wrapper');
  var $parent = $inputWrapper.parent();

  // Remove old dropdown if any, clean state:
  $parent.find('.autocomplete-dropdown-list').remove();

  var $cancelSpan = $('<span class="autocomplete-cancel" title="Clear">✕</span>').hide();
  $input.after($cancelSpan);

  // Dropdown is appended immediately after input-wrapper
  var $dropdown = $('<div class="autocomplete-dropdown-list"></div>');
  $inputWrapper.after($dropdown);

  function positionDropdown() {
    var wrapperOffset = $inputWrapper.offset();
    var wrapperHeight = $inputWrapper.outerHeight();
    var wrapperWidth = $inputWrapper.outerWidth();
    $dropdown.css({
      position: 'absolute',
      left: wrapperOffset.left,
      top: wrapperOffset.top + wrapperHeight,
      width: wrapperWidth,
      minWidth: '160px'
    });
  }

  function showCancel() { $cancelSpan.show(); }
  function hideCancel() { $cancelSpan.hide(); }

  $cancelSpan.on('click', function() {
    $input.val('');
    $dropdown.empty().hide();
    hideCancel();
    $input.trigger('focus');
  });

  function fetchSuggestions(query) {
    if (query.length < 3) return $.Deferred().resolve([]).promise();
    return $.getJSON('/bin/searchcities', { query: query })
      .then(function(data) {
        return (data && data.success) ? data.predictions : [];
      });
  }

  function renderDropdown(predictions) {
    if (!predictions.length) {
      $dropdown.empty().hide();
      if ($input.val().length === 0) hideCancel();
      return;
    }
    showCancel();
    var html = $.map(predictions, function(item) {
      var safeDesc = $('<div/>').text(item.description).html();
      return (
        '<div class="dropdown-item" tabindex="0">' +
          '<div class="main-text">' + item.main_text + '</div>' +
          '<div class="description">' + safeDesc + '</div>' +
        '</div>'
      );
    }).join('');
    $dropdown.html(html).show();
    positionDropdown();

    // Listeners for selection/cursor
    $dropdown.find('.dropdown-item').each(function(idx) {
      $(this).on('click keypress', function(e) {
        if (e.type === 'click' || (e.type === 'keypress' && (e.which === 13 || e.which === 32))) {
          $input.val(predictions[idx].description);
          setTimeout(function() { $input[0].setSelectionRange($input.val().length, $input.val().length); }, 0);
          $dropdown.empty().hide();
          showCancel();
        }
      });
    });
  }

  var lastQuery = '';
  $input.on('input', function() {
    var val = $(this).val();
    if (val.length < 3) {
      $dropdown.empty().hide();
      hideCancel();
      lastQuery = '';
      return;
    }
    showCancel();
    if (val === lastQuery) return;
    lastQuery = val;
    fetchSuggestions(val).then(renderDropdown);
  });

  // Keep positioned on resize/scroll
  $(window).on('resize scroll', function() {
    if ($dropdown.is(':visible')) positionDropdown();
  });

  // Hide dropdown on outside click
  $(document).on('click', function(e) {
    if (!$dropdown[0].contains(e.target) && e.target !== $input[0]) {
      $dropdown.empty().hide();
    }
  });
});
