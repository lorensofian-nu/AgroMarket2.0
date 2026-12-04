const productoMovimiento = document.getElementById('productoId');
const tipoMovimiento = document.getElementById('tipo');
const medidaMovimiento = document.getElementById('medida');
const cantidadMovimiento = document.getElementById('cantidad');
const pesoMovimiento = document.getElementById('pesoKg');
const grupoMedida = document.getElementById('medida-movimiento');
const grupoCantidad = document.getElementById('cantidad-movimiento');
const grupoPeso = document.getElementById('peso-movimiento');

if (pesoMovimiento.value || grupoPeso.querySelector('.field-error')) {
    medidaMovimiento.value = 'kg';
}

function actualizarMedidaMovimiento() {
    const producto = productoMovimiento.selectedOptions[0];
    const admitePeso = producto.dataset.porPeso === 'true';
    const ajuste = tipoMovimiento.value === 'AJUSTE';
    if (!admitePeso) {
        medidaMovimiento.value = 'unidades';
    }
    const enKg = medidaMovimiento.value === 'kg';
    const etiqueta = ajuste ? 'Nuevo total' : 'Cantidad';

    grupoMedida.hidden = !admitePeso;
    grupoCantidad.hidden = enKg;
    grupoPeso.hidden = !enKg;
    cantidadMovimiento.disabled = enKg;
    cantidadMovimiento.required = !enKg;
    cantidadMovimiento.min = ajuste ? '0' : '1';
    pesoMovimiento.disabled = !enKg;
    pesoMovimiento.required = enKg;
    pesoMovimiento.min = ajuste ? '0' : '0.001';
    grupoCantidad.querySelector('label').textContent = `${etiqueta} (${producto.dataset.unidad || 'unidades de venta'})`;
    grupoPeso.querySelector('label').textContent = `${etiqueta} (kg)`;
}

productoMovimiento.addEventListener('change', actualizarMedidaMovimiento);
tipoMovimiento.addEventListener('change', actualizarMedidaMovimiento);
medidaMovimiento.addEventListener('change', actualizarMedidaMovimiento);
actualizarMedidaMovimiento();
