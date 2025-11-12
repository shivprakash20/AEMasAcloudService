$(document).ready(function() {
  function toRadians(degrees) {
    return degrees * (Math.PI / 180);
  }

  function haversineDistance(lat1, lon1, lat2, lon2) {
    const R = 6371; // Earth radius in km
    const dLat = toRadians(lat2 - lat1);
    const dLon = toRadians(lon2 - lon1);

    const a =
      Math.sin(dLat / 2) * Math.sin(dLat / 2) +
      Math.cos(toRadians(lat1)) * Math.cos(toRadians(lat2)) *
      Math.sin(dLon / 2) * Math.sin(dLon / 2);

    const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    return R * c;
  }

  function setupAutocomplete($input, apiUrl) {
    var $inputWrapper = $input.closest('.input-wrapper');

    $inputWrapper.find('.autocomplete-dropdown-list').remove();

    var $cancelSpan = $('<span class="autocomplete-cancel" title="Clear">✕</span>').hide();
    $input.after($cancelSpan);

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
    function hideCancel() {
      $cancelSpan.hide();
      $input.removeData('lat').removeData('lon');
    }

    $cancelSpan.on('click', function() {
      $input.val('');
      $dropdown.empty().hide();
      hideCancel();
      $input.trigger('focus');
    });

    function fetchSuggestions(query) {
      if (query.length < 3) return $.Deferred().resolve([]).promise();
      return $.getJSON(apiUrl, { query: query })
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
          '<div class="dropdown-item" tabindex="0" data-lat="' + item.latitude + '" data-lon="' + item.longitude + '">' +
            '<div class="main-text">' + item.main_text + '</div>' +
            '<div class="description">' + safeDesc + '</div>' +
          '</div>'
        );
      }).join('');
      $dropdown.html(html).show();
      positionDropdown();

      $dropdown.find('.dropdown-item').each(function(idx) {
        $(this).on('click keypress', function(e) {
          if (e.type === 'click' || (e.type === 'keypress' && (e.which === 13 || e.which === 32))) {
            $input.val(predictions[idx].description);

            var lat = $(this).data('lat');
            var lon = $(this).data('lon');
            $input.data('lat', lat);
            $input.data('lon', lon);

            setTimeout(function() {
              $input[0].setSelectionRange($input.val().length, $input.val().length);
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
      if (val === lastQuery) return;
      lastQuery = val;
      fetchSuggestions(val).then(renderDropdown);
    });

    $(window).on('resize scroll', function() {
      if ($dropdown.is(':visible')) positionDropdown();
    });

    $(document).on('click', function(e) {
      if (!$dropdown[0].contains(e.target) && e.target !== $input[0]) {
        $dropdown.empty().hide();
      }
    });
  }

  setupAutocomplete($('#pickup'), '/bin/searchcities');
  setupAutocomplete($('#drop'), '/bin/searchcities');

  $('.distance-calculator').on('click', function(e) {
    e.preventDefault();

    var $pickup = $('#pickup');
    var $drop = $('#drop');

    var lat1 = $pickup.data('lat');
    var lon1 = $pickup.data('lon');
    var lat2 = $drop.data('lat');
    var lon2 = $drop.data('lon');

    if (lat1 === undefined || lon1 === undefined || lat2 === undefined || lon2 === undefined) {
      alert('Please select both pickup and drop locations from the suggestions.');
      return;
    }

    var distance = haversineDistance(lat1, lon1, lat2, lon2);

    var $resultDiv = $('#distance-result');
    if ($resultDiv.length === 0) {
      $resultDiv = $('<div id="distance-result" style="margin-top:16px; font-weight:bold; font-size:18px; text-align:center;"></div>');
      $(this).after($resultDiv);
    }
    $resultDiv.text(`Distance between locations: ${distance.toFixed(2)} km`);

    $resultDiv.text(`Distance between locations: ${distance.toFixed(2)} km`).show();

    //Hide the div after 2 minutes
    setTimeout(function() {
      $resultDiv.fadeOut();
    }, 60000); // 120000 ms = 2 minutes

  });
});
