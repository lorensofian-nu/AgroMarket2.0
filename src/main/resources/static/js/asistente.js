(function () {
    const toggleBtn = document.getElementById('agrobot-toggle');
    const panel = document.getElementById('agrobot-panel');
    const closeBtn = document.getElementById('agrobot-close');
    const messagesEl = document.getElementById('agrobot-messages');
    const form = document.getElementById('agrobot-form');
    const input = document.getElementById('agrobot-input');
    const chipsContainer = document.getElementById('agrobot-chips');

    if (!toggleBtn || !panel || !messagesEl || !form || !input) {
        return;
    }

    function togglePanel(forceOpen) {
        const isOpen = forceOpen !== undefined ? forceOpen : panel.classList.contains('agrobot-hidden');
        panel.classList.toggle('agrobot-hidden', !isOpen);
        toggleBtn.setAttribute('aria-expanded', String(isOpen));
        if (isOpen) {
            input.focus();
        }
    }

    toggleBtn.addEventListener('click', () => togglePanel());
    if (closeBtn) {
        closeBtn.addEventListener('click', () => togglePanel(false));
    }

    function appendMessage(text, isUser, productos) {
        const wrapper = document.createElement('div');
        wrapper.className = isUser ? 'agrobot-msg agrobot-msg-user' : 'agrobot-msg agrobot-msg-bot';

        const bubble = document.createElement('div');
        bubble.className = 'agrobot-bubble';
        bubble.textContent = text;
        wrapper.appendChild(bubble);

        if (Array.isArray(productos) && productos.length > 0) {
            const list = document.createElement('div');
            list.className = 'agrobot-products';
            productos.forEach((p) => {
                const card = document.createElement('a');
                card.className = 'agrobot-product-card';
                card.href = p.url;

                const title = document.createElement('strong');
                title.textContent = p.nombre;

                const meta = document.createElement('span');
                const precioTxt = Number(p.precio).toLocaleString('es-CO');
                meta.textContent = `$${precioTxt} COP / ${p.unidadVenta} · ${p.ubicacion}`;

                card.appendChild(title);
                card.appendChild(meta);
                list.appendChild(card);
            });
            wrapper.appendChild(list);
        }

        messagesEl.appendChild(wrapper);
        messagesEl.scrollTop = messagesEl.scrollHeight;
    }

    function renderChips(sugerencias) {
        if (!chipsContainer || !Array.isArray(sugerencias)) {
            return;
        }
        chipsContainer.innerHTML = '';
        sugerencias.forEach((texto) => {
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'agrobot-chip';
            btn.textContent = texto;
            btn.addEventListener('click', () => enviarConsulta(texto));
            chipsContainer.appendChild(btn);
        });
    }

    async function enviarConsulta(texto) {
        const limpio = texto.trim();
        if (!limpio) {
            return;
        }
        appendMessage(limpio, true);
        input.value = '';

        const csrfToken = document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
        const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content');

        const headers = { 'Content-Type': 'application/json' };
        if (csrfToken && csrfHeader) {
            headers[csrfHeader] = csrfToken;
        }

        try {
            const res = await fetch('/api/asistente/chat', {
                method: 'POST',
                headers,
                body: JSON.stringify({ mensaje: limpio })
            });
            const data = await res.json();
            appendMessage(data.respuesta || 'No pude procesar tu consulta.', false, data.productos);
            if (Array.isArray(data.sugerencias) && data.sugerencias.length > 0) {
                renderChips(data.sugerencias);
            }
        } catch (err) {
            appendMessage('Error de conexión con AgroBot. Intenta nuevamente.', false);
        }
    }

    form.addEventListener('submit', (e) => {
        e.preventDefault();
        enviarConsulta(input.value);
    });

    if (chipsContainer) {
        chipsContainer.querySelectorAll('.agrobot-chip').forEach((btn) => {
            btn.addEventListener('click', () => enviarConsulta(btn.textContent));
        });
    }
})();
