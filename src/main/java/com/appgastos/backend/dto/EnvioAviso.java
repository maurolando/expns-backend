package com.appgastos.backend.dto;

import com.appgastos.backend.models.SuscripcionPush;

public record EnvioAviso(SuscripcionPush destino, Aviso aviso) {
}
