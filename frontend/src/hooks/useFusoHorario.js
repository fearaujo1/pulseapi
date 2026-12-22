import { useEffect, useState } from "react";

import { configuracaoService } from "../services/configuracaoService.js";

// Fuso horário em vigor no sistema (ex.: "America/Sao_Paulo").
// Buscado uma vez e mantido em memória; a tela de configurações
// atualiza o valor ao salvar um novo fuso.
let fusoEmCache = null;
let requisicaoEmAndamento = null;

export function definirFusoHorarioEmCache(fusoHorario) {
    fusoEmCache = fusoHorario || null;
}

function carregarFusoHorario() {
    if (!requisicaoEmAndamento) {
        requisicaoEmAndamento = configuracaoService
            .buscarFusoHorario()
            .then((data) => {
                fusoEmCache = data?.fusoHorario || null;
                return fusoEmCache;
            })
            .catch(() => null)
            .finally(() => {
                requisicaoEmAndamento = null;
            });
    }

    return requisicaoEmAndamento;
}

export function useFusoHorario() {
    const [fusoHorario, setFusoHorario] = useState(fusoEmCache);

    useEffect(() => {
        if (fusoEmCache) return undefined;

        let ativo = true;

        carregarFusoHorario().then((fuso) => {
            if (ativo && fuso) setFusoHorario(fuso);
        });

        return () => {
            ativo = false;
        };
    }, []);

    return fusoHorario;
}
