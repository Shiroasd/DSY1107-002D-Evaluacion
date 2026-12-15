package com.retail.inventory.consumer;

import com.retail.inventory.dto.InventarioMovimientoEvent;
import com.retail.inventory.dto.InventarioAlertaEvent;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InventarioMovimientoValidator {
    private final Validator validator;

    public InventarioMovimientoEvent validar(ConsumerRecord<String, InventarioMovimientoEvent> record) {
        InventarioMovimientoEvent event = record.value();
        validar(event, record.key());
        return event;
    }

    public void validar(InventarioMovimientoEvent event, String key) {
        if (event == null || !validator.validate(event).isEmpty()
            || !event.productoId().toString().equals(key)
            || event.diferencia() != event.stockNuevo() - event.stockAnterior()
            || !switch (event.tipo()) {
                case CREACION -> event.stockAnterior() == 0;
                case ENTRADA -> event.diferencia() > 0;
                case SALIDA -> event.diferencia() < 0;
                case AJUSTE -> event.diferencia() != 0;
            }) {
            throw new EventoInvalidoException("Movimiento de inventario invalido");
        }
    }

    public void validar(InventarioAlertaEvent event, String key) {
        if (event == null || !validator.validate(event).isEmpty()
            || !event.productoId().toString().equals(key) || event.stockActual() > event.umbral()) {
            throw new EventoInvalidoException("Alerta de inventario invalida");
        }
    }

    public static class EventoInvalidoException extends IllegalArgumentException {
        public EventoInvalidoException(String message) {
            super(message);
        }
    }
}
