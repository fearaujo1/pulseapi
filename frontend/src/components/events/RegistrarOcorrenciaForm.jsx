import {
    AlertTriangle,
    ClipboardList,
    Send,
} from "lucide-react";

import FloatingInput from "../common/FloatingInput.jsx";
import FloatingSelect from "../common/FloatingSelect.jsx";
import FloatingTextarea from "../common/FloatingTextarea.jsx";
import { dataHoraLocalAgora } from "./dataHoraLocal.js";

const tipoOptions = [
    {
        value: "FALHA_EQUIPAMENTO",
        label: "Falha de equipamento",
    },
    {
        value: "PARADA_LINHA",
        label: "Parada de linha",
    },
    {
        value: "MANUTENCAO",
        label: "Manutenção",
    },
    {
        value: "OUTRO",
        label: "Outro",
    },
];

function RegistrarOcorrenciaForm({
                                     formData,
                                     onChange,
                                     onSubmit,
                                     equipamentos = [],
                                     loadingEquipamentos = false,
                                     submitLoading = false,
                                     fusoHorario = null,
                                 }) {
    const equipamentoOptions =
        equipamentos.map(
            (equipamento) => ({
                value: String(
                    equipamento.id
                ),
                label: [
                    equipamento.codigo,
                    equipamento.nome,
                ]
                    .filter(Boolean)
                    .join(" - "),
                searchText: [
                    equipamento.codigo,
                    equipamento.nome,
                    equipamento.modelo,
                    equipamento.fabricante,
                ]
                    .filter(Boolean)
                    .join(" "),
            })
        );

    return (
        <form
            onSubmit={onSubmit}
            className="w-full max-w-3xl rounded-2xl border border-slate-200 bg-white shadow-sm"
        >
            <header className="flex items-center gap-3 rounded-t-2xl border-b border-slate-200 px-6 py-5">
                <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-red-50 text-red-600">
                    <AlertTriangle
                        size={20}
                        aria-hidden="true"
                    />
                </div>

                <div>
                    <h2 className="text-lg font-bold text-slate-900">
                        Nova ocorrência
                    </h2>

                    <p className="mt-0.5 text-xs text-slate-500">
                        Informe o problema identificado
                        no chão de fábrica.
                    </p>
                </div>
            </header>

            <div className="p-6">
                <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
                    <FloatingInput
                        name="titulo"
                        label="Título"
                        type="text"
                        value={formData.titulo}
                        onChange={(value) =>
                            onChange(
                                "titulo",
                                value
                            )
                        }
                        placeholder="Ex.: Falha na impressora"
                        maxLength={255}
                        disabled={submitLoading}
                        required
                    />

                    <FloatingSelect
                        name="tipo"
                        label="Tipo"
                        value={formData.tipo}
                        options={tipoOptions}
                        onChange={(value) =>
                            onChange(
                                "tipo",
                                value
                            )
                        }
                        disabled={submitLoading}
                        required
                    />

                    <FloatingSelect
                        name="equipamentoId"
                        label="Equipamento"
                        value={
                            formData.equipamentoId
                        }
                        options={
                            equipamentoOptions
                        }
                        onChange={(value) =>
                            onChange(
                                "equipamentoId",
                                value
                            )
                        }
                        placeholder="Selecione um equipamento"
                        filter
                        filterPlaceholder="Pesquisar por código ou nome..."
                        loading={
                            loadingEquipamentos
                        }
                        loadingText="Carregando equipamentos..."
                        emptyMessage="Nenhum equipamento encontrado"
                        disabled={submitLoading}
                        required
                        className="md:col-span-2"
                    />

                    <FloatingInput
                        name="detectadoEm"
                        label="Início da parada"
                        type="datetime-local"
                        value={formData.detectadoEm}
                        onChange={(value) =>
                            onChange(
                                "detectadoEm",
                                value
                            )
                        }
                        max={dataHoraLocalAgora(fusoHorario)}
                        helperText="Informe quando a parada começou. Operadores só podem informar horários já decorridos do próprio turno."
                        disabled={submitLoading}
                        required
                        className="md:col-span-2"
                    />

                    <FloatingTextarea
                        name="descricao"
                        label="Descrição"
                        value={
                            formData.descricao
                        }
                        onChange={(value) =>
                            onChange(
                                "descricao",
                                value
                            )
                        }
                        placeholder="Descreva o que aconteceu..."
                        maxLength={255}
                        disabled={submitLoading}
                        className="md:col-span-2"
                    />
                </div>

                <div className="mt-5 flex gap-3 rounded-xl border border-blue-200 bg-blue-50 p-3">
                    <ClipboardList
                        size={17}
                        aria-hidden="true"
                        className="mt-0.5 shrink-0 text-blue-600"
                    />

                    <div>
                        <p className="text-xs font-semibold text-blue-800">
                            Registro operacional
                        </p>

                        <p className="mt-0.5 text-[11px] leading-5 text-blue-700">
                            O registro ficará disponível
                            para acompanhamento da equipe
                            responsável.
                        </p>
                    </div>
                </div>

                <button
                    type="submit"
                    disabled={
                        submitLoading ||
                        loadingEquipamentos
                    }
                    className="mt-6 flex h-10 w-full items-center justify-center gap-2 rounded-lg bg-blue-600 text-xs font-semibold text-white transition hover:bg-blue-700 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-500 focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-60"
                >
                    {submitLoading ? (
                        <>
                            <span
                                aria-hidden="true"
                                className="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"
                            />

                            Registrando...
                        </>
                    ) : (
                        <>
                            <Send
                                size={14}
                                aria-hidden="true"
                            />

                            Registrar ocorrência
                        </>
                    )}
                </button>
            </div>
        </form>
    );
}

export default RegistrarOcorrenciaForm;