// Valores no formato aceito por <input type="datetime-local"> ("AAAA-MM-DDTHH:mm").
// O backend recebe o mesmo texto como LocalDateTime, no fuso do sistema.

function doisDigitos(valor) {
    return String(valor).padStart(2, "0");
}

function agoraNoNavegador() {
    const agora = new Date();

    return [
        agora.getFullYear(),
        "-",
        doisDigitos(agora.getMonth() + 1),
        "-",
        doisDigitos(agora.getDate()),
        "T",
        doisDigitos(agora.getHours()),
        ":",
        doisDigitos(agora.getMinutes()),
    ].join("");
}

// Horário atual no fuso do sistema. Sem fuso (ainda não carregado ou
// inválido), usa o relógio do navegador.
export function dataHoraLocalAgora(fusoHorario) {
    if (!fusoHorario) return agoraNoNavegador();

    try {
        const partes = Object.fromEntries(
            new Intl.DateTimeFormat("en-CA", {
                timeZone: fusoHorario,
                year: "numeric",
                month: "2-digit",
                day: "2-digit",
                hour: "2-digit",
                minute: "2-digit",
                hourCycle: "h23",
            })
                .formatToParts(new Date())
                .map((parte) => [parte.type, parte.value])
        );

        return `${partes.year}-${partes.month}-${partes.day}T${partes.hour}:${partes.minute}`;
    } catch {
        return agoraNoNavegador();
    }
}

// Converte "2026-12-22T09:30:00" (resposta da API) para "2026-12-22T09:30".
export function paraInputDataHora(valor) {
    return valor ? String(valor).slice(0, 16) : "";
}
