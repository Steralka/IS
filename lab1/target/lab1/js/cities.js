const CITIES_API_BASE = 'api/cities';
const HUMANS_API = 'api/humans';

// ===== state =====
let allCities = [];
let filteredCities = [];
let allHumans = [];

let editingCityId = null;
let editingCityCreationDate = null; // keep creationDate for create/edit

let cityCurrentPage = 1;
let cityPageSize = 10;
let citySortField = null;
let citySortDir = 'asc';

// ===== helpers =====
function formatZdt(raw) {
    if (!raw) return '';
    // ZonedDateTime from Jackson looks like: 2026-01-19T01:23:45.123+02:00[Europe/Helsinki]
    const noZone = raw.split('[')[0];
    return noZone.replace('T', ' ').substring(0, 19);
}

function formatDate(raw) {
    if (!raw) return '';
    // java.util.Date is serialized as timestamp (ms) or ISO depending on mapper; handle both
    if (typeof raw === 'number') {
        const d = new Date(raw);
        return d.toISOString().replace('T', ' ').substring(0, 16);
    }
    return raw.toString().replace('T', ' ').substring(0, 16);
}

function showCityGlobalError(msg) {
    const el = document.getElementById('cityGlobalError');
    if (!el) return;
    el.style.display = 'block';
    el.textContent = msg;
}

function hideCityGlobalError() {
    const el = document.getElementById('cityGlobalError');
    if (!el) return;
    el.style.display = 'none';
    el.textContent = '';
}

function showCityFormError(msg) {
    const el = document.getElementById('cityFormError');
    if (!el) return;
    el.style.display = 'block';
    el.textContent = msg;
}

function hideCityFormError() {
    const el = document.getElementById('cityFormError');
    if (!el) return;
    el.style.display = 'none';
    el.textContent = '';
}

// ===== load =====
async function loadHumans() {
    try {
        const resp = await fetch(HUMANS_API);
        if (!resp.ok) throw new Error('Не удалось загрузить список губернаторов (код ' + resp.status + ')');
        allHumans = await resp.json();
        renderGovernorSelect();
    } catch (e) {
        const msg = (e && e.message) ? e.message : String(e);
        showCityGlobalError('Ошибка загрузки списка губернаторов: ' + msg + '. Проверьте соединение с сервером.');
        console.error(e);
    }
}

function renderGovernorSelect(selectedId = null) {
    const sel = document.getElementById('cityGovernorSelect');
    if (!sel) return;
    sel.innerHTML = '';

    const optNone = document.createElement('option');
    optNone.value = '';
    optNone.textContent = '(без governor)';
    sel.appendChild(optNone);

    allHumans.forEach(h => {
        const opt = document.createElement('option');
        opt.value = h.id;
        opt.textContent = `${h.name} (id=${h.id})`;
        if (selectedId != null && Number(selectedId) === Number(h.id)) opt.selected = true;
        sel.appendChild(opt);
    });
}

async function loadCities() {
    try {
        const resp = await fetch(CITIES_API_BASE);
        if (!resp.ok) throw new Error('Не удалось загрузить города (код ' + resp.status + ')');
        allCities = await resp.json();
        console.log('loadCities: loaded', allCities.length, 'cities');
        filteredCities = allCities.slice();
        cityCurrentPage = 1;
        renderCitiesTable();
        syncCitiesCountTop();
        hideCityGlobalError();
    } catch (e) {
        console.error('loadCities error:', e);
        showCityGlobalError(e.message);
    }
}

// ===== sorting =====
function sortCitiesBy(field) {
    if (citySortField === field) citySortDir = citySortDir === 'asc' ? 'desc' : 'asc';
    else {
        citySortField = field;
        citySortDir = 'asc';
    }
    renderCitiesTable();
}

function compareCities(a, b) {
    if (!citySortField) return 0;
    let av = null;
    let bv = null;

    const getGovName = (c) => (c.governor && c.governor.name) ? c.governor.name : '';
    const getStr = (x) => (x == null ? '' : x.toString().toLowerCase());

    switch (citySortField) {
        case 'id': av = a.id; bv = b.id; break;
        case 'name': av = getStr(a.name); bv = getStr(b.name); break;
        case 'x': av = Number(a.coordinates?.x) || 0; bv = Number(b.coordinates?.x) || 0; break;
        case 'y': av = Number(a.coordinates?.y) || 0; bv = Number(b.coordinates?.y) || 0; break;
        case 'creationDate': av = getStr(formatZdt(a.creationDate)); bv = getStr(formatZdt(b.creationDate)); break;
        case 'area': av = Number(a.area) || 0; bv = Number(b.area) || 0; break;
        case 'population': av = Number(a.population) || 0; bv = Number(b.population) || 0; break;
        case 'establishmentDate': av = getStr(formatDate(a.establishmentDate)); bv = getStr(formatDate(b.establishmentDate)); break;
        case 'capital': av = (a.capital === true ? 2 : (a.capital === false ? 1 : 0)); bv = (b.capital === true ? 2 : (b.capital === false ? 1 : 0)); break;
        case 'metersAboveSeaLevel': av = Number(a.metersAboveSeaLevel) || 0; bv = Number(b.metersAboveSeaLevel) || 0; break;
        case 'climate': av = getStr(a.climate); bv = getStr(b.climate); break;
        case 'government': av = getStr(a.government); bv = getStr(b.government); break;
        case 'standardOfLiving': av = getStr(a.standardOfLiving); bv = getStr(b.standardOfLiving); break;
        case 'governor': av = getStr(getGovName(a)); bv = getStr(getGovName(b)); break;
        default:
            return 0;
    }

    let cmp;
    if (typeof av === 'number' && typeof bv === 'number') cmp = av - bv;
    else {
        if (av < bv) cmp = -1;
        else if (av > bv) cmp = 1;
        else cmp = 0;
    }
    return citySortDir === 'asc' ? cmp : -cmp;
}

// ===== table & pagination =====
function renderCitiesTable() {
    const tbody = document.getElementById('citiesTableBody');
    if (!tbody) return;
    tbody.innerHTML = '';

    let data = filteredCities.slice();
    if (citySortField) data.sort(compareCities);

    const total = data.length;
    const totalPages = Math.max(1, Math.ceil(total / cityPageSize));
    if (cityCurrentPage > totalPages) cityCurrentPage = totalPages;
    if (cityCurrentPage < 1) cityCurrentPage = 1;

    const start = (cityCurrentPage - 1) * cityPageSize;
    const end = start + cityPageSize;
    const pageItems = data.slice(start, end);

    pageItems.forEach(city => {
        const tr = document.createElement('tr');
        const cap = city.capital === true ? 'true' : (city.capital === false ? 'false' : 'null');
        const gov = (city.governor && city.governor.name) ? city.governor.name : '';
        const x = city.coordinates ? city.coordinates.x : '';
        const y = city.coordinates ? city.coordinates.y : '';

        tr.innerHTML = `
            <td>${city.id}</td>
            <td>${city.name}</td>
            <td>${x}</td>
            <td>${y}</td>
            <td>${formatZdt(city.creationDate)}</td>
            <td>${city.area}</td>
            <td>${city.population}</td>
            <td>${formatDate(city.establishmentDate)}</td>
            <td>${cap}</td>
            <td>${city.metersAboveSeaLevel}</td>
            <td>${city.climate}</td>
            <td>${city.government}</td>
            <td>${city.standardOfLiving}</td>
            <td>${gov}</td>
            <td>
                <button onclick="startEditCity(${city.id})">Редактировать</button>
                <button class="danger" onclick="deleteCity(${city.id})">Удалить</button>
            </td>
        `;
        tbody.appendChild(tr);
    });

    updateCityPaginationInfo(totalPages);
}

function updateCityPaginationInfo(totalPages) {
    const info = document.getElementById('cityPageInfo');
    if (info) info.textContent = `Страница ${cityCurrentPage} из ${totalPages}`;

    const prev = document.getElementById('cityPrevPage');
    const next = document.getElementById('cityNextPage');
    if (prev) prev.disabled = cityCurrentPage <= 1;
    if (next) next.disabled = cityCurrentPage >= totalPages;
}

// Синхронизировать верхний счетчик с отображением количества записей и менять цвет кнопки фильтра
function syncCitiesCountTop() {
    try {
        const top = document.getElementById('citiesTotalCountTop');
        const filterBtn = document.getElementById('filterToggleBtn');
        
        if (!top) {
            console.warn('syncCitiesCountTop: element citiesTotalCountTop not found');
            return;
        }
        
        const allCount = allCities.length;
        const filteredCount = filteredCities.length;
        const isFiltered = filteredCount !== allCount;
        
        console.log('syncCitiesCountTop: allCount=', allCount, 'filteredCount=', filteredCount, 'isFiltered=', isFiltered);
        
        // Update button color if filter is active
        if (filterBtn) {
            if (isFiltered) {
                filterBtn.classList.add('active');
                filterBtn.style.backgroundColor = '#dc2626'; // красный цвет
                filterBtn.style.borderColor = 'rgba(220, 38, 38, .65)';
                filterBtn.style.boxShadow = '0 10px 18px rgba(220, 38, 38, .25)';
                console.log('Filter is active - button color changed to red');
            } else {
                filterBtn.classList.remove('active');
                filterBtn.style.backgroundColor = 'var(--primary)'; // синий цвет (по умолчанию)
                filterBtn.style.borderColor = 'rgba(37, 99, 235, .65)';
                filterBtn.style.boxShadow = '0 10px 18px rgba(37, 99, 235, .18)';
                console.log('Filter is inactive - button color back to blue');
            }
        } else {
            console.warn('filterToggleBtn not found');
        }
        
        // Update counter text
        if (filteredCount === allCount) {
            top.textContent = allCount > 0 ? allCount : '0';
        } else {
            top.textContent = filteredCount > 0 ? filteredCount : '0';
        }
    } catch (err) {
        console.warn('syncCitiesCountTop error', err);
    }
}

// ===== filters =====
function resetFilter(elementId, type) {
    const element = document.getElementById(elementId);
    if (!element) return;
    if (type === 'select') {
        if (element.multiple) {
            Array.from(element.options).forEach(opt => opt.selected = false);
        } else {
            element.selectedIndex = 0;
        }
    } else if (type === 'input') {
        element.value = '';
    } else {
        // backward compatible: if only id passed, clear value
        element.value = '';
    }
}

function resetGovernorFilter() {
    const input = document.getElementById('fGovernor');
    const checkbox = document.getElementById('fGovernorNone');
    if (input) input.value = '';
    if (checkbox) checkbox.checked = false;
    applyColumnFilters();
}

function toggleFiltersPanel() {
    const panel = document.getElementById('filtersPanel');
    const form = document.getElementById('cityEditSection');
    if (!panel) return;
    const isHidden = panel.style.display === 'none' || panel.style.display === '';
    // Close form if it's open
    if (form && form.style.display === 'block') form.style.display = 'none';
    panel.style.display = isHidden ? 'block' : 'none';

    // Add margin to table to make room for floating panel
    const table = document.querySelector('table');
    if (table) {
        if (isHidden) {
            setTimeout(() => {
                const panelHeight = panel.offsetHeight;
                table.style.marginTop = (panelHeight + 20) + 'px';
            }, 0);
        } else {
            table.style.marginTop = '16px';
        }
    }
}

function resetAllCityFilters() {
    // Reset text inputs
    const ids = ['fId','fName','fX','fY','fArea','fPopulation','fMeters','fCreationDate','fEstablishmentDate','fGovernor'];
    ids.forEach(id => { const el = document.getElementById(id); if (el) el.value = ''; });
    const govNone = document.getElementById('fGovernorNone');
    if (govNone) govNone.checked = false;
    // Reset checkboxes for enum fields
    document.querySelectorAll('.capital-filter').forEach(cb => cb.checked = false);
    document.querySelectorAll('.climate-filter').forEach(cb => cb.checked = false);
    document.querySelectorAll('.government-filter').forEach(cb => cb.checked = false);
    document.querySelectorAll('.sol-filter').forEach(cb => cb.checked = false);
    // Apply filters to refresh table
    applyColumnFilters();
}

// ===== column filters =====
function applyColumnFilters() {
    console.log('applyColumnFilters called, allCities.length:', allCities.length);
    
    // Apply main filters from filter panel
    const idVal = (document.getElementById('fId')?.value || '').trim().toLowerCase();
    const nameVal = (document.getElementById('fName')?.value || '').trim().toLowerCase();
    const xVal = (document.getElementById('fX')?.value || '').trim().toLowerCase();
    const yVal = (document.getElementById('fY')?.value || '').trim().toLowerCase();
    const areaVal = (document.getElementById('fArea')?.value || '').trim().toLowerCase();
    const populationVal = (document.getElementById('fPopulation')?.value || '').trim().toLowerCase();
    const metersVal = (document.getElementById('fMeters')?.value || '').trim().toLowerCase();
    const creationDateVal = (document.getElementById('fCreationDate')?.value || '').trim().toLowerCase();
    const establishmentDateVal = (document.getElementById('fEstablishmentDate')?.value || '').trim().toLowerCase();
    const governorVal = (document.getElementById('fGovernor')?.value || '').trim().toLowerCase();
    const governorNone = document.getElementById('fGovernorNone')?.checked === true;
    
    // Get multiple selected values for enum fields
    const capitalValues = Array.from(document.querySelectorAll('.capital-filter:checked')).map(cb => cb.value);
    const climateValues = Array.from(document.querySelectorAll('.climate-filter:checked')).map(cb => cb.value);
    const governmentValues = Array.from(document.querySelectorAll('.government-filter:checked')).map(cb => cb.value);
    const solValues = Array.from(document.querySelectorAll('.sol-filter:checked')).map(cb => cb.value);

    console.log('Filter values:', { idVal, nameVal, capitalValues, climateValues, governmentValues, solValues });

    filteredCities = allCities.filter(c => {
        const gov = (c.governor && c.governor.name) ? c.governor.name : '';
        const cap = c.capital === true ? 'true' : (c.capital === false ? 'false' : 'null');
        const x = c.coordinates ? c.coordinates.x : '';
        const y = c.coordinates ? c.coordinates.y : '';
        
        // Main filter panel
        let ok = true;
        if (idVal && !c.id.toString().includes(idVal)) ok = false;
        if (nameVal && !(c.name || '').toLowerCase().includes(nameVal)) ok = false;
        if (xVal && !x.toString().toLowerCase().includes(xVal)) ok = false;
        if (yVal && !y.toString().toLowerCase().includes(yVal)) ok = false;
        if (areaVal && !c.area.toString().includes(areaVal)) ok = false;
        if (populationVal && !c.population.toString().includes(populationVal)) ok = false;
        if (metersVal && !c.metersAboveSeaLevel.toString().toLowerCase().includes(metersVal)) ok = false;
        if (creationDateVal && !formatZdt(c.creationDate).toLowerCase().includes(creationDateVal)) ok = false;
        if (establishmentDateVal && !formatDate(c.establishmentDate).toLowerCase().includes(establishmentDateVal)) ok = false;
        if (governorNone) {
            if (c.governor != null) ok = false;
        } else if (governorVal && !gov.toLowerCase().includes(governorVal)) {
            ok = false;
        }
        
        // Multiple select enum filters
        if (capitalValues.length > 0 && !capitalValues.includes(cap)) ok = false;
        if (climateValues.length > 0 && !climateValues.includes(c.climate)) ok = false;
        if (governmentValues.length > 0 && !governmentValues.includes(c.government)) ok = false;
        if (solValues.length > 0 && !solValues.includes(c.standardOfLiving)) ok = false;
        
        return ok;
    });

    console.log('After filter: filteredCities.length:', filteredCities.length);

    cityCurrentPage = 1;
    renderCitiesTable();
    syncCitiesCountTop();
}

// ===== CRUD UI =====
function openCityModal() {
    const sec = document.getElementById('cityEditSection');
    const filterPanel = document.getElementById('filtersPanel');
    
    // Close filters if they're open
    if (filterPanel && filterPanel.style.display === 'block') {
        filterPanel.style.display = 'none';
        const table = document.querySelector('table');
        if (table) table.style.marginTop = '16px';
    }
    
    if (sec) {
        sec.style.display = 'block';
        // Add margin to table to make room for floating form - calculate height dynamically
        setTimeout(() => {
            const table = document.querySelector('table');
            const formHeight = sec.offsetHeight;
            if (table) table.style.marginTop = (formHeight + 20) + 'px';
        }, 0);
    }
}

function closeCityModal() {
    const sec = document.getElementById('cityEditSection');
    if (sec) {
        sec.style.display = 'none';
        // Reset table margin
        const table = document.querySelector('table');
        if (table) table.style.marginTop = '16px';
    }
}

function startCreateCity() {
    const sec = document.getElementById('cityEditSection');
    const isOpen = sec && sec.style.display === 'block';
    
    if (isOpen) {
        closeCityModal();
        return;
    }
    
    editingCityCreationDate = new Date().toISOString();
    editingCityId = null;
    document.getElementById('cityEditTitle').textContent = 'Новый город';
    fillCityForm(null);
    openCityModal();
}

function fillCityForm(city) {
    
    // remember creationDate (required by backend)
    if (city && city.creationDate) editingCityCreationDate = city.creationDate;
    if (!city && !editingCityCreationDate) editingCityCreationDate = new Date().toISOString();
document.getElementById('cityName').value = city?.name || '';
    document.getElementById('cityX').value = city?.coordinates?.x ?? '';
    document.getElementById('cityY').value = city?.coordinates?.y ?? '';
    document.getElementById('cityArea').value = city?.area ?? '';
    document.getElementById('cityPopulation').value = city?.population ?? '';

    // date expects YYYY-MM-DD, API returns dd.MM.yyyy
    const est = city?.establishmentDate;
    if (est) {
        // Parse dd.MM.yyyy -> yyyy-mm-dd
        const parts = est.split('.');
        if (parts.length === 3) {
            const yyyy = parts[2];
            const mm = parts[1].padStart(2, '0');
            const dd = parts[0].padStart(2, '0');
            document.getElementById('cityEstablishmentDate').value = `${yyyy}-${mm}-${dd}`;
        } else {
            document.getElementById('cityEstablishmentDate').value = '';
        }
    } else {
        document.getElementById('cityEstablishmentDate').value = '';
    }

    const cap = city?.capital;
    document.getElementById('cityCapital').value = cap === true ? 'true' : (cap === false ? 'false' : 'null');

    document.getElementById('cityMeters').value = city?.metersAboveSeaLevel ?? '';
    document.getElementById('cityClimate').value = city?.climate || '';
    document.getElementById('cityGovernment').value = city?.government || '';
    document.getElementById('citySoL').value = city?.standardOfLiving || '';

    document.getElementById('cityGovernorNew').value = '';
    renderGovernorSelect(city?.governor?.id ?? null);

    hideCityFormError();
}

async function startEditCity(id) {
    try {
        const resp = await fetch(`${CITIES_API_BASE}/${id}`);
        if (!resp.ok) throw new Error('Не удалось получить город (код ' + resp.status + ')');
        const city = await resp.json();
        editingCityId = id;
        document.getElementById('cityEditTitle').textContent = 'Редактирование города id=' + id;
        fillCityForm(city);
        openCityModal();
    } catch (e) {
        showCityGlobalError(e.message);
    }
}

function cancelCityEdit() {
    editingCityId = null;
    closeCityModal();
}

function resetCityForm() {
    document.getElementById('cityName').value = '';
    document.getElementById('cityX').value = '';
    document.getElementById('cityY').value = '';
    document.getElementById('cityArea').value = '';
    document.getElementById('cityPopulation').value = '';
    document.getElementById('cityEstablishmentDate').value = '';
    document.getElementById('cityCapital').value = 'null';
    document.getElementById('cityMeters').value = '';
    document.getElementById('cityClimate').value = '';
    document.getElementById('cityGovernment').value = '';
    document.getElementById('citySoL').value = '';
    document.getElementById('cityGovernorSelect').selectedIndex = 0;
    document.getElementById('cityGovernorNew').value = '';
    const err = document.getElementById('cityFormError');
    if (err) err.style.display = 'none';
}

function buildCityFromForm() {
    const name = document.getElementById('cityName').value.trim();
    const x = Number(document.getElementById('cityX').value);
    const yRaw = document.getElementById('cityY').value;
    const y = yRaw === '' ? null : Number(yRaw);
    const area = Number(document.getElementById('cityArea').value);
    const population = Number(document.getElementById('cityPopulation').value);

    const estRaw = document.getElementById('cityEstablishmentDate').value;
    let establishmentDate = null;
    if (estRaw) {
        const parts = estRaw.split('-');
        if (parts.length === 3) {
            establishmentDate = `${parts[2]}.${parts[1]}.${parts[0]}`;
        }
    }

    const capRaw = document.getElementById('cityCapital').value;
    const capital = capRaw === 'true' ? true : (capRaw === 'false' ? false : null);

    const meters = Number(document.getElementById('cityMeters').value);
    const climate = document.getElementById('cityClimate').value;
    const government = document.getElementById('cityGovernment').value;
    const sol = document.getElementById('citySoL').value;

    const govNew = document.getElementById('cityGovernorNew').value.trim();
    const govSel = document.getElementById('cityGovernorSelect').value;

    let governor = null;
    if (govNew) {
        governor = { name: govNew };
    } else if (govSel) {
        const found = allHumans.find(h => Number(h.id) === Number(govSel));
        if (found) governor = { id: found.id, name: found.name };
        else governor = { id: Number(govSel) };
    }

    return {
        name,
        coordinates: { x, y },
        creationDate: editingCityCreationDate || new Date().toISOString(),
        area,
        population,
        establishmentDate,
        capital,
        metersAboveSeaLevel: meters,
        climate,
        government,
        standardOfLiving: sol,
        governor
    };
}

async function saveCity() {
    try {
        hideCityFormError();
        
        const name = document.getElementById('cityName').value.trim();
        const climate = document.getElementById('cityClimate').value;
        const government = document.getElementById('cityGovernment').value;
        const sol = document.getElementById('citySoL').value;
        const govSel = document.getElementById('cityGovernorSelect').value;
        const govNew = document.getElementById('cityGovernorNew').value.trim();
        
        if (!name) throw new Error('Заполните название города');
        if (!climate) throw new Error('Выберите климат');
        if (!government) throw new Error('Выберите форму правления');
        if (!sol) throw new Error('Выберите уровень жизни');
        if (govNew && govSel) throw new Error('Выберите либо существующего, либо нового губернатора');
        
        const payload = buildCityFromForm();
        const isEdit = editingCityId != null;
        const url = isEdit ? `${CITIES_API_BASE}/${editingCityId}` : CITIES_API_BASE;
        const method = isEdit ? 'PUT' : 'POST';

        const resp = await fetch(url, {
            method,
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        let data = null;
        try {
            data = await resp.json();
        } catch (parseErr) {
            const txt = await resp.text().catch(() => '');
            data = { error: txt || resp.statusText || ('HTTP ' + resp.status) };
        }
        if (!resp.ok) throw new Error((data && data.error) ? data.error : ('Ошибка сохранения (код ' + resp.status + ')') + '. Проверьте введённые поля и соединение.');

        closeCityModal();
        editingCityId = null;
        await loadHumans();
        await loadCities();
    } catch (e) {
        const msg = (e && e.message) ? e.message : String(e);
        showCityFormError('Ошибка при сохранении: ' + msg);
    }
}

async function deleteCity(id) {
    if (!confirm('Удалить город id=' + id + '?')) return;
    try {
        const resp = await fetch(`${CITIES_API_BASE}/${id}`, { method: 'DELETE' });
        let data = null;
        try {
            data = await resp.json();
        } catch (parseErr) {
            const txt = await resp.text().catch(() => '');
            data = { error: txt || resp.statusText || ('HTTP ' + resp.status) };
        }
        if (!resp.ok) throw new Error((data && data.error) ? data.error : ('Ошибка удаления (код ' + resp.status + ')'));
        await loadHumans();
        await loadCities();
    } catch (e) {
        const msg = (e && e.message) ? e.message : String(e);
        showCityGlobalError('Ошибка при удалении: ' + msg + '. Попробуйте обновить страницу и повторить операцию.');
    }
}

// ===== websocket for live updates =====
function connectWs() {
    try {
        const proto = (location.protocol === 'https:') ? 'wss:' : 'ws:';
        const wsUrl = proto + '//' + location.host + location.pathname.replace(/\/[^/]*$/, '/') + 'ws/updates';
        const ws = new WebSocket(wsUrl);
        ws.onmessage = async (ev) => {
            if (ev.data === 'citiesChanged') {
                await loadHumans();
                await loadCities();
            }
        };
        ws.onclose = () => setTimeout(connectWs, 1500);
    } catch (e) {
        const msg = (e && e.message) ? e.message : String(e);
        showCityGlobalError('WebSocket недоступен: ' + msg + '. Обновите страницу или проверьте сервер.');
        console.warn('WS unavailable', e);
    }
}

// ===== init =====
document.addEventListener('DOMContentLoaded', async () => {
    const govSelect = document.getElementById('cityGovernorSelect');
    const govInput = document.getElementById('cityGovernorNew');
    if (govSelect && govInput) {
        govSelect.addEventListener('change', () => {
            if (govSelect.value) govInput.value = '';
        });
        govInput.addEventListener('input', () => {
            if (govInput.value.trim()) govSelect.value = '';
        });
    }
    // pagination controls
    document.getElementById('cityPrevPage')?.addEventListener('click', () => {
        cityCurrentPage -= 1;
        renderCitiesTable();
    });
    document.getElementById('cityNextPage')?.addEventListener('click', () => {
        cityCurrentPage += 1;
        renderCitiesTable();
    });
    document.getElementById('cityPageSizeSelect')?.addEventListener('change', (e) => {
        cityPageSize = Number(e.target.value) || 10;
        cityCurrentPage = 1;
        renderCitiesTable();
    });

    await loadHumans();
    await loadCities();
    connectWs();
    try {
        syncCitiesCountTop();
        const tbody = document.getElementById('citiesTableBody');
        if (tbody) {
            const tObserver = new MutationObserver(syncCitiesCountTop);
            tObserver.observe(tbody, { childList: true, subtree: true });
        }
    } catch (err) {
        console.warn('init sync observers', err);
    }
});