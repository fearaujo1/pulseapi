// Valores no formato aceito por <input type="datetime-local"> ("AAAA-MM-DDTHH:mm"),
// no fuso do navegador. O backend recebe o mesmo texto como LocalDateTime.

function doisDigitos(valor) {
    return String(valor).padStart(2, "0");
}

export function dataHoraLocalAgora() {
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

// Converte "2026-12-22T09:30:00" (resposta da API) para "2026-12-22T09:30".
export function paraInputDataHora(valor) {
    return valor ? String(valor).slice(0, 16) : "";
}
