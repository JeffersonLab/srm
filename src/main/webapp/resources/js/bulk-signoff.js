var jlab = jlab || {};
jlab.srm = jlab.srm || {};
jlab.srm.bulkSignoff = function (systemsArray, data) {
    $(".filter-form").hide();
    $("#required-span").text("");

    var $table = $('<table class="data-table"><thead><tr><th>System</th><th>Progress</th><th>Signoffs Set</th></tr></thead><tbody></tbody></table>'),
        $div = $("#bulk-div");

    $div.append($table);

    $.each(systemsArray, function (index, $obj) {
        var $tr = $('<tr><td></td><td>Queued</td><td></td></tr>');
        $tr.find("td:first-child").attr("data-id", $obj.val()).text($obj.text().trim());
        $div.find("tbody").append($tr);
    });

    $div.append('<p id="bulk-total"></p>');

    var rows = $div.find("tbody tr").toArray();

    jlab.srm.bulkRequest(rows, data, 0);
};
jlab.srm.bulkRequest = function (rows, data, total) {
    if (rows.length === 0) {
        $("#bulk-total").text("Finished: " + total + " signoffs set");
        return;
    }

    var $tds = $(rows.shift()).find("td"),
        systemId = $tds.eq(0).attr("data-id");

    $tds.eq(1).text("Working...");

    var url = jlab.contextPath + "/setup/ajax/bulk-signoff",
        request = $.extend({systemId: systemId}, data);

    var promise = jlab.doAjaxJsonPostRequest(url, request, null, false);

    promise.done(function (json) {
        $tds.eq(1).text('Done');
        $tds.eq(2).text(json.count);
        total = total + json.count;
    });

    promise.fail(function () {
        $tds.eq(1).text('Failed');
    });

    promise.always(function () {
        jlab.srm.bulkRequest(rows, data, total);
    });
};
/* Lists the category's systems, only the group's if one is chosen */
jlab.srm.refreshSystemList = function (clearSelection) {
    var $select = $("#system-select");

    if (clearSelection) {
        $select.val(null).trigger('change');
    }

    var request = jlab.srm.filterSystemListByCategory($("#category-select").val(), "#system-select", "", true, true,
        $("#group-select").val());

    if (request) {
        request.done(function () {
            $select.trigger('change');
        });
    }
};
jlab.srm.selectedText = function (selector) {
    return $(selector + " option:selected").map(function () {
        return $(this).text().trim();
    }).get().join(", ");
};
$(document).on("change", "#category-select", function () {
    jlab.srm.refreshSystemList(true);
});
$(document).on("change", "#group-select", function () {
    jlab.srm.refreshSystemList(false);
});
$(document).on("click", "#select-all-link", function () {

    var systemsArray = [];

    $("#system-select option").each(function (index, obj) {
        var val = $(obj).val();
        systemsArray.push(val);
    });

    $("#system-select").val(systemsArray).trigger('change');

    return false;
});
$(document).on("click", "#select-none-link", function () {
    $("#system-select").val(null).trigger('change');

    return false;
});
$(document).on("click", "#submit-button", function () {
    var comment = $("#comment").val(),
        statusId = $("#status-select").val(),
        groupId = $("#group-select").val(),
        regionIdArray = $("#region-select").val() || [],
        excludeRegionIdArray = $("#exclude-region-select").val() || [],
        currentStatusIdArray = $("#current-status-select").val() || [],
        systemsArray = [];

    $("#system-select option:selected").each(function (index, obj) {
        systemsArray.push($(obj));
    });

    if (systemsArray.length === 0) {
        alert('Please select at least one system');
        return false;
    }

    if (statusId === '') {
        alert('Please select a status');
        return false;
    }

    if (comment === '') {
        alert('Please provide a comment');
        return false;
    }

    var regions = regionIdArray.length === 0 ? 'every region' : jlab.srm.selectedText("#region-select");

    if (excludeRegionIdArray.length > 0) {
        regions = regions + ', except ' + jlab.srm.selectedText("#exclude-region-select");
    }

    var message = 'Set ' + jlab.srm.selectedText("#status-select") + ' for:\n\n' +
        'Systems: ' + systemsArray.length + '\n' +
        'Group: ' + (groupId === '' ? 'every responsible group' : jlab.srm.selectedText("#group-select")) + '\n' +
        'Regions: ' + regions + '\n' +
        'Current status: ' + (currentStatusIdArray.length === 0 ? 'any' : jlab.srm.selectedText("#current-status-select")) +
        '\n\nThere is no undo. Continue?';

    if (confirm(message)) {
        jlab.srm.bulkSignoff(systemsArray, {
            groupId: groupId,
            regionId: regionIdArray,
            excludeRegionId: excludeRegionIdArray,
            currentStatusId: currentStatusIdArray,
            statusId: statusId,
            comment: comment
        });
    }

    return false;
});
$(function () {
    $("#system-select, #region-select, #exclude-region-select, #current-status-select").select2({
        width: 450
    });

    $("#system-select").closest(".li-value").css("visibility", "visible");
});
