package io.github.el_ermitanho.elcolgado.app.ui.tema

import io.github.el_ermitanho.arcanos.ui.ArcanosFamilias
import io.github.el_ermitanho.arcanos.ui.arcanosFamiliasGoogle
import io.github.el_ermitanho.elcolgado.app.R

/** Letras de Arcanos UI. Sin Play Services caen a las del sistema. */
val familias: ArcanosFamilias by lazy { arcanosFamiliasGoogle(R.array.arcanos_fuentes_certs) }
