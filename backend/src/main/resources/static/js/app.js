function printResult(data) {
    if (typeof data === 'string') {
        $('#result').text(data);
        return;
    }
    $('#result').text(JSON.stringify(data, null, 2));
}

function printLoading(title) {
    $('#result').text(title + '\nLoading...');
}

function handleError(xhr) {
    const response = xhr.responseJSON || xhr.responseText || xhr.statusText;
    printResult({
        success: false,
        status: xhr.status,
        error: response
    });
}

function apiGet(url, title) {
    printLoading(title);
    $.ajax({
        url: url,
        method: 'GET',
        success: printResult,
        error: handleError
    });
}

function apiPost(url, body, title) {
    printLoading(title);
    $.ajax({
        url: url,
        method: 'POST',
        contentType: 'application/json',
        data: JSON.stringify(body),
        success: printResult,
        error: handleError
    });
}

$(function () {
    $('#btnHealth').on('click', function () {
        apiGet('/api/system/health', 'Health Check');
    });

    $('#btnServiceRoot').on('click', function () {
        apiGet('/api/odata/service-root', 'OData Service Root');
    });

    $('#btnMetadata').on('click', function () {
        apiGet('/api/odata/metadata', 'OData Metadata');
    });

    $('#btnGetEntitySet').on('click', function () {
        const entitySet = $('#entitySet').val();
        const query = $('#queryOption').val();
        const url = '/api/odata/entity?entitySet=' + encodeURIComponent(entitySet)
            + '&query=' + encodeURIComponent(query);

        apiGet(url, 'OData EntitySet GET');
    });

    $('#btnGetByKey').on('click', function () {
        const entitySet = $('#keyEntitySet').val();
        const keyName = $('#keyName').val();
        const keyValue = $('#keyValue').val();

        const url = '/api/odata/entity/'
            + encodeURIComponent(entitySet) + '/'
            + encodeURIComponent(keyName) + '/'
            + encodeURIComponent(keyValue);

        apiGet(url, 'OData GET By Key');
    });

    $('#btnAction').on('click', function () {
        const body = {
            entitySet: $('#actionEntitySet').val(),
            keyName: $('#actionKeyName').val(),
            keyValue: $('#actionKeyValue').val(),
            actionName: $('#actionName').val(),
            body: {}
        };

        apiPost('/api/odata/action', body, 'OData Bound Action POST');
    });

    $('#btnRfcCall').on('click', function () {
        let importParams = {};

        try {
            importParams = JSON.parse($('#importParams').val() || '{}');
        } catch (e) {
            printResult({
                success: false,
                message: 'Import Parameters JSON 형식이 올바르지 않습니다.',
                error: e.message
            });
            return;
        }

        const body = {
            functionName: $('#functionName').val(),
            importParams: importParams
        };

        apiPost('/api/rfc/call', body, 'RFC CALL');
    });

    $('#btnClear').on('click', function () {
        $('#result').text('Ready.');
    });
});
