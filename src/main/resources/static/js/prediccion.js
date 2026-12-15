(function () {
    // Al venir de "Ver serie y estadísticas" el resumen queda visible sin hacer scroll manual.
    const comparacion = document.getElementById('comparacion');
    if (comparacion) {
        comparacion.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }

    const selectProd = document.getElementById('predProducto');
    const inputRegion = document.getElementById('predRegion');
    const inputUnidad = document.getElementById('predUnidad');
    if (selectProd && inputRegion && inputUnidad) {
        selectProd.addEventListener('change', function () {
            const opt = selectProd.options[selectProd.selectedIndex];
            if (!opt || !opt.value) {
                return;
            }
            if (opt.dataset.region) {
                inputRegion.value = opt.dataset.region;
            }
            if (opt.dataset.unidad) {
                inputUnidad.value = opt.dataset.unidad;
            }
        });
    }

    const canvas = document.getElementById('prediccionChart');
    const data = window.PREDICCION_DATA;
    if (!canvas || !data || !Array.isArray(data.historial) || data.historial.length === 0) {
        return;
    }

    const ctx = canvas.getContext('2d');
    const puntos = data.historial.map((item) => ({
        fecha: item.fecha ?? item.key ?? Object.keys(item)[0],
        precio: Number(item.precio ?? item.value ?? Object.values(item)[0])
    }));
    puntos.push({
        fecha: data.fechaObjetivo,
        precio: Number(data.precioEstimado),
        esEstimacion: true
    });

    const w = canvas.width;
    const h = canvas.height;
    const padLeft = 75;
    const padRight = 35;
    const padTop = 25;
    const padBottom = 45;
    const plotW = w - padLeft - padRight;
    const plotH = h - padTop - padBottom;

    const precios = puntos.map((p) => p.precio);
    let minP = Math.min(...precios);
    let maxP = Math.max(...precios);
    if (minP === maxP) {
        minP = Math.max(0, minP * 0.9);
        maxP = maxP * 1.1 || 100;
    }
    const margen = (maxP - minP) * 0.12;
    minP = Math.max(0, minP - margen);
    maxP = maxP + margen;

    const xFor = (i) => padLeft + (puntos.length === 1 ? plotW / 2 : (i / (puntos.length - 1)) * plotW);
    const yFor = (val) => padTop + plotH - ((val - minP) / (maxP - minP)) * plotH;

    ctx.clearRect(0, 0, w, h);
    ctx.font = '12px Inter, system-ui, sans-serif';

    // Grid horizontal
    ctx.strokeStyle = '#d7ecc3';
    ctx.fillStyle = '#4E6642';
    ctx.lineWidth = 1;
    for (let i = 0; i <= 4; i++) {
        const val = minP + ((maxP - minP) * i) / 4;
        const y = yFor(val);
        ctx.beginPath();
        ctx.moveTo(padLeft, y);
        ctx.lineTo(w - padRight, y);
        ctx.stroke();
        ctx.fillText('$' + Math.round(val).toLocaleString('es-CO'), 8, y + 4);
    }

    // Serie histórica
    const lastHistIdx = puntos.length - 2;
    ctx.strokeStyle = '#5B9E29';
    ctx.lineWidth = 3;
    ctx.beginPath();
    for (let i = 0; i <= lastHistIdx; i++) {
        const x = xFor(i);
        const y = yFor(puntos[i].precio);
        if (i === 0) ctx.moveTo(x, y);
        else ctx.lineTo(x, y);
    }
    ctx.stroke();

    // Segmento proyectado (punteado naranja cosecha)
    if (lastHistIdx >= 0) {
        ctx.save();
        ctx.setLineDash([7, 5]);
        ctx.strokeStyle = '#E8833A';
        ctx.lineWidth = 3;
        ctx.beginPath();
        ctx.moveTo(xFor(lastHistIdx), yFor(puntos[lastHistIdx].precio));
        ctx.lineTo(xFor(puntos.length - 1), yFor(puntos[puntos.length - 1].precio));
        ctx.stroke();
        ctx.restore();
    }

    // Puntos y etiquetas de fechas clave
    puntos.forEach((p, idx) => {
        const x = xFor(idx);
        const y = yFor(p.precio);
        ctx.fillStyle = p.esEstimacion ? '#E8833A' : '#5B9E29';
        ctx.beginPath();
        ctx.arc(x, y, p.esEstimacion ? 6 : 4, 0, Math.PI * 2);
        ctx.fill();

        if (idx === 0 || idx === lastHistIdx || idx === puntos.length - 1) {
            ctx.fillStyle = '#1A2E14';
            ctx.textAlign = idx === puntos.length - 1 ? 'right' : (idx === 0 ? 'left' : 'center');
            ctx.fillText(p.fecha, x, h - 14);
        }
    });
})();
