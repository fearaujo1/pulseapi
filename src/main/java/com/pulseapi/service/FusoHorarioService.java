package com.pulseapi.service;

import com.pulseapi.dto.configuracao.FusoHorarioOpcaoDTO;
import com.pulseapi.dto.configuracao.FusoHorarioRequestDTO;
import com.pulseapi.dto.configuracao.FusoHorarioResponseDTO;
import com.pulseapi.entity.configuracao.ConfiguracaoSistema;
import com.pulseapi.exception.BusinessException;
import com.pulseapi.repository.ConfiguracaoSistemaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.TimeZone;
import java.util.regex.Pattern;

/*
 * Controla o fuso horário de todo o sistema.
 *
 * Os horários são gravados como LocalDateTime (sem fuso) e gerados com
 * LocalDateTime.now() em várias partes do código, inclusive em entidades.
 * Por isso o fuso configurado é aplicado como fuso padrão da JVM: todas
 * essas chamadas passam a segui-lo sem precisar de injeção.
 *
 * - Padrão: horário de Brasília (America/Sao_Paulo), aplicado em main()
 *   antes de o Spring iniciar.
 * - Depois que os beans são criados e antes de os agendadores começarem,
 *   o fuso salvo em ConfiguracaoSistema é aplicado.
 * - Ao alterar o fuso nas configurações, a mudança vale na hora.
 *
 * Registros já gravados não são convertidos: continuam com o horário de
 * parede em que foram gravados.
 */
@Service
public class FusoHorarioService implements SmartInitializingSingleton {

    public static final String PADRAO = "America/Sao_Paulo";

    private static final Logger log =
            LoggerFactory.getLogger(FusoHorarioService.class);

    // Apenas fusos geográficos da base IANA, além de UTC.
    private static final Pattern FUSOS_GEOGRAFICOS = Pattern.compile(
            "^(Africa|America|Antarctica|Asia|Atlantic|Australia|Europe|Indian|Pacific)/.+"
    );

    private final ConfiguracaoSistemaService configuracaoSistemaService;
    private final ConfiguracaoSistemaRepository configuracaoSistemaRepository;
    private final Clock clock;

    public FusoHorarioService(
            ConfiguracaoSistemaService configuracaoSistemaService,
            ConfiguracaoSistemaRepository configuracaoSistemaRepository,
            Clock clock
    ) {
        this.configuracaoSistemaService = configuracaoSistemaService;
        this.configuracaoSistemaRepository = configuracaoSistemaRepository;
        this.clock = clock;
    }

    public static void aplicarPadrao() {
        aplicar(ZoneId.of(PADRAO));
    }

    @Override
    public void afterSingletonsInstantiated() {
        ZoneId fuso = resolver(
                configuracaoSistemaService.buscarEntity().getFusoHorario()
        );

        aplicar(fuso);

        log.info("Fuso horário do sistema: {}", fuso.getId());
    }

    public FusoHorarioResponseDTO buscar() {
        ZoneId fuso = ZoneId.systemDefault();

        return new FusoHorarioResponseDTO(
                fuso.getId(),
                deslocamento(fuso),
                LocalDateTime.now(clock)
        );
    }

    public List<FusoHorarioOpcaoDTO> listar() {
        return ZoneId.getAvailableZoneIds()
                .stream()
                .filter(FusoHorarioService::permitido)
                .map(ZoneId::of)
                .sorted(
                        Comparator
                                .comparing((ZoneId fuso) ->
                                        fuso.getRules().getOffset(Instant.now()))
                                .reversed()
                                .thenComparing(ZoneId::getId)
                )
                .map(fuso -> new FusoHorarioOpcaoDTO(
                        fuso.getId(),
                        deslocamento(fuso)
                ))
                .toList();
    }

    @Transactional
    public FusoHorarioResponseDTO atualizar(FusoHorarioRequestDTO dto) {
        String id = dto.fusoHorario().trim();

        if (!permitido(id)) {
            throw new BusinessException(
                    "Fuso horário inválido: " + id + "."
            );
        }

        ConfiguracaoSistema config =
                configuracaoSistemaService.buscarEntity();

        String anterior = config.getFusoHorario();

        config.setFusoHorario(id);
        configuracaoSistemaRepository.save(config);

        aplicar(ZoneId.of(id));

        log.info(
                "Fuso horário do sistema alterado de {} para {}",
                anterior,
                id
        );

        return buscar();
    }

    static ZoneId resolver(String id) {
        if (id == null || !permitido(id)) {
            return ZoneId.of(PADRAO);
        }

        return ZoneId.of(id);
    }

    static boolean permitido(String id) {
        return id != null
                && ("UTC".equals(id) || FUSOS_GEOGRAFICOS.matcher(id).matches())
                && ZoneId.getAvailableZoneIds().contains(id);
    }

    private static void aplicar(ZoneId fuso) {
        TimeZone.setDefault(TimeZone.getTimeZone(fuso));
    }

    private static String deslocamento(ZoneId fuso) {
        String offset = fuso.getRules()
                .getOffset(Instant.now())
                .getId();

        return "Z".equals(offset) ? "+00:00" : offset;
    }
}
