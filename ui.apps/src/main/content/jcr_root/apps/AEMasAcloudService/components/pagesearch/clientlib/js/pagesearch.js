$(document).ready(function() {

  function setupPageSearchAutocomplete($input, apiUrl) {
    var $inputWrapper = $input.closest('.input-wrapper');

    // Remove any existing artifacts for safety
    $inputWrapper.find('.autocomplete-dropdown-list').remove();
    $inputWrapper.find('.autocomplete-cancel').remove();

    // Clear (X) button
    var $cancelSpan = $('<span class="autocomplete-cancel" title="Clear">✕</span>').hide();
    $input.after($cancelSpan);

    // Dropdown container (for results)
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

    function showCancel() {
      $cancelSpan.show();
    }

    function hideCancel() {
      $cancelSpan.hide();
      // Clear saved page data (like we did earlier for lat/lon)
      $input.removeData('pagePath')
            .removeData('pageTitle')
            .removeData('pageName');
    }

    $cancelSpan.on('click', function() {
      $input.val('');
      $dropdown.empty().hide();
      hideCancel();
      $input.trigger('focus');
    });

    // Call AEM servlet /bin/searchpages?query=...
    function fetchSuggestions(query) {
      if (query.length < 3) {
        return $.Deferred().resolve([]).promise();
      }

      return $.getJSON(apiUrl, { query: query })
        .then(function(data) {
          if (data && data.success && $.isArray(data.results)) {
            return data.results; // [{page_title,page_path,page_name,...}]
          }
          return [];
        })
        .fail(function() {
          return [];
        });
    }

    function renderDropdown(results) {
      if (!results || !results.length) {
        $dropdown.empty().hide();
        if ($input.val().length === 0) {
          hideCancel();
        }
        return;
      }

      showCancel();

      var html = $.map(results, function(item) {
        var title    = item.page_title || '';
        var pagePath = item.page_path || '';
        var pageName = item.page_name || '';

        var safeTitle = $('<div/>').text(title).html();
        var safePath  = $('<div/>').text(pagePath).html();

        return (
          '<div class="dropdown-item" tabindex="0" ' +
            'data-path="' + pagePath + '" ' +
            'data-title="' + title + '" ' +
            'data-name="' + pageName + '">' +
            '<div class="main-text">' + safeTitle + '</div>' +
            '<div class="description">' + safePath + '</div>' +
          '</div>'
        );
      }).join('');

      $dropdown.html(html).show();
      positionDropdown();

      // Click / keyboard selection
      $dropdown.find('.dropdown-item').each(function(idx) {
        $(this).on('click keypress', function(e) {
          if (e.type === 'click' || (e.type === 'keypress' && (e.which === 13 || e.which === 32))) {
            var result   = results[idx];
            var title    = result.page_title || '';
            var pagePath = result.page_path || '';
            var pageName = result.page_name || '';

            // Fill input with page title
            $input.val(title);

            // Save selected page details on input (like lat/lon)
            $input.data('pagePath', pagePath);
            $input.data('pageTitle', title);
            $input.data('pageName', pageName);

            // Put cursor at end
            setTimeout(function() {
              if ($input[0].setSelectionRange) {
                var len = $input.val().length;
                $input[0].setSelectionRange(len, len);
              }
            }, 0);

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

      if (val === lastQuery) {
        return;
      }

      lastQuery = val;
      fetchSuggestions(val).then(renderDropdown);
    });

    // Reposition on resize/scroll
    $(window).on('resize scroll', function() {
      if ($dropdown.is(':visible')) {
        positionDropdown();
      }
    });

    // Close dropdown when clicking outside
    $(document).on('click', function(e) {
      if (!$dropdown[0].contains(e.target) && e.target !== $input[0]) {
        $dropdown.empty().hide();
      }
    });
  }

  // Support multiple Page Search components per page
  $('.pagesearch-component-wrapper').each(function() {
    var $component = $(this);
    var $input     = $component.find('.pagesearch-input');
    var $button    = $component.find('.pagesearch-navigator');

    if ($input.length) {
      setupPageSearchAutocomplete($input, '/bin/searchpages');
    }

    // Button click → open selected page in new tab
    $button.on('click', function(e) {
      e.preventDefault();

      var pagePath = $input.data('pagePath');

      if (!pagePath) {
        alert('Please select a page from the suggestions first.');
        return;
      }

      var url = pagePath;
      if (!/\.html($|\?)/.test(url)) {
        url += '.html';
      }

      window.open(url, '_blank');
    });
  });

});
