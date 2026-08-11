function showResult(data, isError) {
    const formatted = formatResult(data);

    $('#result')
        .removeClass('is-success is-error')
        .addClass(isError ? 'is-error' : 'is-success')
        .text(formatted);
}

function printLoading(title) {
    $('#result')
        .removeClass('is-success is-error')
        .text(title + '\nLoading...');
}

function formatResult(data) {
    if (data === null || data === undefined) {
        return '';
    }

    /*
     * jQuery가 JSON으로 파싱한 경우
     */
    if (typeof data === 'object') {
        const copied = normalizeObject(data);
        return JSON.stringify(copied, null, 2);
    }

    /*
     * 문자열 응답인 경우
     */
    if (typeof data === 'string') {
        const parsed = parseJsonText(data);

        if (typeof parsed === 'object') {
            return JSON.stringify(normalizeObject(parsed), null, 2);
        }

        return parsed;
    }

    return String(data);
}

function normalizeObject(obj) {
    if (obj === null || obj === undefined) {
        return obj;
    }

    /*
     * 배열이면 내부 값도 재귀 처리
     */
    if (Array.isArray(obj)) {
        return obj.map(function (item) {
            return normalizeObject(item);
        });
    }

    /*
     * 일반 object 처리
     */
    if (typeof obj === 'object') {
        const copied = {};

        Object.keys(obj).forEach(function (key) {
            const value = obj[key];

            /*
             * Spring ApiResponse<String> 형태:
             * {
             *   success: true,
             *   message: "OK",
             *   data: "{\"value\":[...]}"
             * }
             *
             * data 또는 error 안쪽 문자열이 JSON이면 한 번 더 파싱
             */
            if (typeof value === 'string') {
                copied[key] = parseJsonText(value);
            } else {
                copied[key] = normalizeObject(value);
            }
        });

        return copied;
    }

    return obj;
}

function parseJsonText(text) {
    if (text === null || text === undefined) {
        return text;
    }

    let value = String(text).trim();

    /*
     * Java/Spring 응답 문자열 안에 \r\n, \n, \t가 문자 그대로 들어온 경우 처리
     */
    value = value
        .replace(/\\r\\n/g, '\n')
        .replace(/\\n/g, '\n')
        .replace(/\\t/g, '\t');

    /*
     * 1차 JSON parse
     */
    try {
        return JSON.parse(value);
    } catch (e) {
        // JSON이 아니면 다음 처리
    }

    /*
     * JSON 문자열이 한 번 더 감싸진 경우 처리
     * 예: "\"{\\\"value\\\":[...]}\""
     */
    try {
        const once = JSON.parse(value);
        if (typeof once === 'string') {
            return JSON.parse(once);
        }
        return once;
    } catch (e) {
        return value;
    }
}

function handleError(xhr) {
    const response = xhr.responseJSON || xhr.responseText || xhr.statusText;

    showResult({
        success: false,
        status: xhr.status,
        error: response
    }, true);
}

function apiGet(url, title, onSuccess) {
    printLoading(title);

    $.ajax({
        url: url,
        method: 'GET',
        success: function (response) {
            showResult(response, false);

            if (typeof onSuccess === 'function') {
                onSuccess(response);
            }
        },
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
        success: function (response) {
            showResult(response, false);
        },
        error: handleError
    });
}

function fillOutputTableNames(response) {
    if (!response || !response.data || !Array.isArray(response.data.tables)) {
        return;
    }

    const tableNames = response.data.tables
        .map(function (table) {
            return table.name;
        })
        .filter(function (name) {
            return !!name;
        });

    if (tableNames.length > 0) {
        $('#outputTableNames').val(tableNames.join(', '));
    }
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

        const url = '/api/odata/entity?entitySet='
            + encodeURIComponent(entitySet)
            + '&query='
            + encodeURIComponent(query);

        apiGet(url, 'OData EntitySet GET');
    });

    $('#btnGetByKey').on('click', function () {
        const entitySet = $('#keyEntitySet').val();
        const keyName = $('#keyName').val();
        const keyValue = $('#keyValue').val();

        const url = '/api/odata/entity/'
            + encodeURIComponent(entitySet)
            + '/'
            + encodeURIComponent(keyName)
            + '/'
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
            showResult({
                success: false,
                message: 'Import Parameters JSON 형식이 올바르지 않습니다.',
                error: e.message
            }, true);
            return;
        }

        const outputTableText = $('#outputTableNames').val() || '';

        const outputTableNames = outputTableText
            .split(',')
            .map(function (name) {
                return name.trim();
            })
            .filter(function (name) {
                return name.length > 0;
            });

        const body = {
            functionName: $('#functionName').val(),
            importParams: importParams,
            outputTableNames: outputTableNames
        };

        apiPost('/api/rfc/call', body, 'RFC CALL');
    });

    $('#btnClear').on('click', function () {
        $('#result')
            .removeClass('is-success is-error')
            .text('Ready.');
    });

    $('#btnRfcMetadata').on('click', function () {
        const functionName = $('#functionName').val();

        if (!functionName) {
            showResult({
                success: false,
                message: 'Function Name을 입력하세요.'
            }, true);
            return;
        }

        apiGet(
            '/api/rfc/metadata/' + encodeURIComponent(functionName),
            'RFC Metadata 조회',
            function (response) {
                fillOutputTableNames(response);
            }
        );
    });
});