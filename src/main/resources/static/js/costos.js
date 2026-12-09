const formularioVenta = document.getElementById('form-venta');
const kgVendidos = formularioVenta.elements.namedItem('kgVendidos');
const precioPorKg = formularioVenta.elements.namedItem('precioPorKg');
const totalVenta = document.getElementById('total-venta');
const formatoPesos = new Intl.NumberFormat('es-CO', { maximumFractionDigits: 0 });

function actualizarTotalVenta() {
    const total = kgVendidos.valueAsNumber * precioPorKg.valueAsNumber;
    totalVenta.value = kgVendidos.validity.valid && precioPorKg.validity.valid && Number.isFinite(total)
        ? `$${formatoPesos.format(total)} COP`
        : '—';
}

document.getElementById('vista-previa-venta').hidden = false;
formularioVenta.addEventListener('input', actualizarTotalVenta);
actualizarTotalVenta();

document.querySelectorAll('form[data-confirmar]').forEach((formulario) => {
    formulario.addEventListener('submit', (evento) => {
        if (!window.confirm(formulario.dataset.confirmar)) {
            evento.preventDefault();
        }
    });
});
