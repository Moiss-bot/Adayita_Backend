package com.adayita.caja.service;

import com.adayita.caja.dto.AperturaCajaRequest;
import com.adayita.caja.dto.CajaResponse;
import com.adayita.caja.dto.CierreCajaRequest;
import com.adayita.caja.dto.ResumenCajaResponse;

import java.time.LocalDate;
import java.util.List;

public interface CajaService {

    CajaResponse abrirCaja(
            AperturaCajaRequest request,
            Long usuarioId,
            String usuarioNombre,
            String authorization
    );

    CajaResponse cerrarCaja(
            Long id,
            CierreCajaRequest request,
            Long usuarioId,
            String usuarioNombre,
            String authorization
    );

    CajaResponse obtenerActual();

    CajaResponse obtenerPorId(Long id);

    CajaResponse obtenerPorFecha(LocalDate fecha);

    List<CajaResponse> listarCajas(
            LocalDate desde,
            LocalDate hasta
    );

    ResumenCajaResponse consultarResumen(
            Long id,
            String authorization
    );
}