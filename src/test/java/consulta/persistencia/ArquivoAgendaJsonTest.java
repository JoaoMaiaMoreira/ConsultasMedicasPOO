package consulta.persistencia;

import consulta.dominio.*;
import consulta.excecao.DominioException;
import consulta.servico.AgendaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ArquivoAgendaJsonTest {
    @TempDir Path pasta;

    @Test void salvaERecuperaCadastrosEConsultas() {
        AgendaService original = new AgendaService();
        Paciente paciente = new Paciente(UUID.randomUUID(), "Maria", "11122233344", "31999990000");
        Profissional medico = new Profissional(UUID.randomUUID(), "Dr. Carlos", EspecialidadeEnum.CARDIOLOGIA, new BigDecimal("180.00"));
        LocalDateTime inicio = LocalDateTime.now().plusDays(2).withMinute(0).withSecond(0).withNano(0);
        PeriodoRecord periodo = new PeriodoRecord(inicio, inicio.plusHours(1));
        original.cadastrarPaciente(paciente);
        original.cadastrarProfissional(medico);
        original.restaurarHorario(medico, periodo);
        original.agendar(paciente, medico, periodo);

        ArquivoAgendaJson arquivo = new ArquivoAgendaJson(pasta.resolve("agenda.json"));
        arquivo.salvar(original);
        AgendaService recuperada = arquivo.carregar();

        assertEquals(1, recuperada.listarPacientes().size());
        assertEquals(1, recuperada.listarTodosProfissionais().size());
        assertEquals(1, recuperada.listarConsultas().size());
        assertEquals("Maria", recuperada.listarPacientes().getFirst().getNome());
        assertTrue(Files.exists(pasta.resolve("agenda.json")));
    }

    @Test void rejeitaJsonComPeriodoInvalido() throws Exception {
        String medicoId = UUID.randomUUID().toString();
        Path caminho = pasta.resolve("agenda-invalida.json");
        String json = """
                {
                  "pacientes": [],
                  "profissionais": [ {
                    "id": "%s", "nome": "Dr. Teste", "especialidade": "CLINICO_GERAL",
                    "ativo": true, "valorConsulta": "100.00"
                  } ],
                  "horarios": [ {
                    "profissionalId": "%s",
                    "inicio": "2026-12-10T11:00",
                    "fim": "2026-12-10T10:00"
                  } ],
                  "consultas": []
                }
                """.formatted(medicoId, medicoId);
        Files.writeString(caminho, json, StandardCharsets.UTF_8);
        ArquivoAgendaJson arquivo = new ArquivoAgendaJson(caminho);
        assertThrows(DominioException.class, arquivo::carregar);
    }

    @Test void rejeitaConsultaAgendadaDeMedicoInativo() throws Exception {
        String pacienteId = UUID.randomUUID().toString();
        String medicoId = UUID.randomUUID().toString();
        String consultaId = UUID.randomUUID().toString();
        Path caminho = pasta.resolve("agenda-inativa.json");
        String json = """
                {
                  "pacientes": [ {
                    "id": "%s", "nome": "Lia", "cpf": "123", "telefone": ""
                  } ],
                  "profissionais": [ {
                    "id": "%s", "nome": "Dr. Inativo", "especialidade": "CLINICO_GERAL",
                    "ativo": false, "valorConsulta": "100.00"
                  } ],
                  "horarios": [ {
                    "profissionalId": "%s",
                    "inicio": "2026-12-10T10:00",
                    "fim": "2026-12-10T11:00"
                  } ],
                  "consultas": [ {
                    "id": "%s", "pacienteId": "%s", "profissionalId": "%s",
                    "inicio": "2026-12-10T10:00", "fim": "2026-12-10T11:00",
                    "status": "AGENDADA", "precoBase": "100.00", "valorFinal": "100.00", "promocao": "Preço fixo"
                  } ]
                }
                """.formatted(pacienteId, medicoId, medicoId, consultaId, pacienteId, medicoId);
        Files.writeString(caminho, json, StandardCharsets.UTF_8);
        ArquivoAgendaJson arquivo = new ArquivoAgendaJson(caminho);
        assertThrows(DominioException.class, arquivo::carregar);
    }
}
