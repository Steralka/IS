const SPECIAL_API = 'api/special';
const CITIES_API = 'api/cities';

let allCities = [];

function showErr(msg) {
    const el = document.getElementById('specialGlobalError');
    if (!el) return;
    el.style.display = 'block';
    el.textContent = msg;
}

function hideErr() {
    const el = document.getElementById('specialGlobalError');
    if (!el) return;
    el.style.display = 'none';
    el.textContent = '';
}

async function apiGet(url) {
    hideErr();
    const resp = await fetch(url);
    const data = await resp.json().catch(() => ({}));
    if (!resp.ok) {
        throw new Error(data.error || ('Ошибка (' + resp.status + ')'));
    }
    return data;
}

async function apiPost(url) {
    hideErr();
    const resp = await fetch(url, { method: 'POST' });
    const data = await resp.json().catch(() => ({}));
    if (!resp.ok) {
        throw new Error(data.error || ('Ошибка (' + resp.status + ')'));
    }
    return data;
}

async function loadCities() {
    try {
        const data = await apiGet(CITIES_API);
        if (!Array.isArray(data)) {
            throw new Error('Не удалось загрузить список городов: ответ не является списком');
        }
        allCities = data;
        renderCitySelects();
    } catch (e) {
        console.error('Не удалось загрузить города:', e);
        showErr(e.message || 'Не удалось загрузить список городов');
        const select1 = document.getElementById('inputId1');
        const select2 = document.getElementById('inputId2');
        if (select1) {
            select1.innerHTML = '<option value="">-- Ошибка загрузки --</option>';
        }
        if (select2) {
            select2.innerHTML = '<option value="">-- Ошибка загрузки --</option>';
        }
    }
}

function renderCitySelects() {
    const select1 = document.getElementById('inputId1');
    const select2 = document.getElementById('inputId2');
    
    if (select1) {
        select1.innerHTML = '<option value="">-- Выберите город --</option>';
        allCities.forEach(city => {
            const opt = document.createElement('option');
            opt.value = city.id;
            opt.textContent = `id:${city.id} - ${city.name} (население: ${city.population})`;
            select1.appendChild(opt);
        });
    }
    
    if (select2) {
        select2.innerHTML = '<option value="">-- Выберите город --</option>';
        allCities.forEach(city => {
            const opt = document.createElement('option');
            opt.value = city.id;
            opt.textContent = `id:${city.id} - ${city.name} (население: ${city.population})`;
            select2.appendChild(opt);
        });
    }
}

function formatResult(data) {
    if (data.message) {
        return data.message;
    }
    if (data.count !== undefined) {
        return `Количество городов: ${data.count}`;
    }
    return JSON.stringify(data, null, 2);
}

document.addEventListener('DOMContentLoaded', () => {
    loadCities();

    document.getElementById('btnMinId')?.addEventListener('click', async () => {
        try {
            const data = await apiGet(`${SPECIAL_API}?op=minId`);
            document.getElementById('resultMinId').textContent = JSON.stringify(data, null, 2);
        } catch (e) {
            showErr(e.message);
        }
    });

    document.getElementById('btnMaxCapital')?.addEventListener('click', async () => {
        try {
            const data = await apiGet(`${SPECIAL_API}?op=maxCapital`);
            document.getElementById('resultMaxCapital').textContent = JSON.stringify(data, null, 2);
        } catch (e) {
            showErr(e.message);
        }
    });

    document.getElementById('btnCountByGovernor')?.addEventListener('click', async () => {
        const name = document.getElementById('inputGovernorName')?.value?.trim() || '';
        try {
            const data = await apiGet(`${SPECIAL_API}?op=countByGovernor&name=${encodeURIComponent(name)}`);
            document.getElementById('resultCountByGovernor').textContent = formatResult(data);
        } catch (e) {
            showErr(e.message);
        }
    });

    document.getElementById('btnRelocate')?.addEventListener('click', async () => {
        const id1 = document.getElementById('inputId1')?.value?.trim();
        const id2 = document.getElementById('inputId2')?.value?.trim();
        try {
            const data = await apiPost(`${SPECIAL_API}?op=relocate&id1=${encodeURIComponent(id1)}&id2=${encodeURIComponent(id2)}`);
            document.getElementById('resultRelocate').textContent = formatResult(data);
            await loadCities(); // Обновляем список городов
        } catch (e) {
            showErr(e.message);
        }
    });

    document.getElementById('btnRelocateHalf')?.addEventListener('click', async () => {
        try {
            const data = await apiPost(`${SPECIAL_API}?op=relocateHalfCapital`);
            document.getElementById('resultRelocateHalf').textContent = formatResult(data);
            await loadCities(); // Обновляем список городов
        } catch (e) {
            showErr(e.message);
        }
    });
});
