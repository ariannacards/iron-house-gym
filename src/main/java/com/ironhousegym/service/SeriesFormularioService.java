package com.ironhousegym.service;

import com.ironhousegym.dto.SesionForm;
import com.ironhousegym.dto.SerieRealForm;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;
import java.util.ArrayList;
import java.util.Arrays;

/** Transporte compacto: una fila real sigue siendo un DTO y una entidad, no texto de bitácora. */
@Service
public class SeriesFormularioService {
    private final JsonMapper mapper;

    public SeriesFormularioService(JsonMapper mapper) { this.mapper = mapper; }

    public void cargar(SesionForm formulario) {
        String json = formulario.getSeriesJson();
        if (json == null || json.isBlank()) return;
        if (!formulario.getSeries().isEmpty())
            throw new IllegalArgumentException("Envía las series una sola vez. Vuelve a abrir el registro de entrenamiento.");
        try {
            SerieRealForm[] filas = mapper.readerFor(SerieRealForm[].class)
                    .with(tools.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .with(tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .without(tools.jackson.databind.DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                    .readValue(json);
            if (filas == null || Arrays.stream(filas).anyMatch(java.util.Objects::isNull))
                throw new IllegalArgumentException();
            formulario.setSeries(new ArrayList<>(Arrays.asList(filas)));
        } catch (Exception ex) {
            throw new IllegalArgumentException("No pudimos leer las series. Revisa los ejercicios, números de serie, repeticiones y pesos antes de volver a enviar.");
        }
    }
}
