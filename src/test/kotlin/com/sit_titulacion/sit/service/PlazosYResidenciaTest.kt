package com.sit_titulacion.sit.service

import com.sit_titulacion.sit.domain.Catalogo
import com.sit_titulacion.sit.repository.CatalogoRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class PlazosYResidenciaTest {

    @Autowired lateinit var catalogoService: CatalogoService
    @Autowired lateinit var catalogoRepository: CatalogoRepository

    @BeforeEach
    fun limpiar() {
        catalogoRepository.deleteAll()
    }

    // ── Fallback sin catálogo (comportamiento original garantizado) ────────────

    @Test
    fun `fallback cubre todas las modalidades conocidas`() {
        assertEquals(6L,  catalogoService.mesesVigenciaPorNombre("Residencia Profesional"))
        assertEquals(18L, catalogoService.mesesVigenciaPorNombre("Tesis"))
        assertEquals(18L, catalogoService.mesesVigenciaPorNombre("Tesina"))
        assertEquals(12L, catalogoService.mesesVigenciaPorNombre("Proyecto de Investigación"))
        assertNull(        catalogoService.mesesVigenciaPorNombre("CENEVAL"))
    }

    @Test
    fun `fallback reconoce residencia por nombre insensible a mayusculas`() {
        assertTrue(catalogoService.esResidenciaPorNombre("residencia profesional"))
        assertTrue(catalogoService.esResidenciaPorNombre("RESIDENCIA PROFESIONAL"))
        assertTrue(catalogoService.esResidenciaPorNombre("Residencia Profesional"))
    }

    @Test
    fun `fallback distingue residencia de otras modalidades`() {
        assertFalse(catalogoService.esResidenciaPorNombre("Tesis"))
        assertFalse(catalogoService.esResidenciaPorNombre("Tesina"))
        assertFalse(catalogoService.esResidenciaPorNombre("CENEVAL"))
        assertFalse(catalogoService.esResidenciaPorNombre("Proyecto de Investigación"))
    }

    // ── Con catálogo poblado ──────────────────────────────────────────────────

    @Test
    fun `modalidad en catalogo sobreescribe el fallback`() {
        catalogoRepository.save(
            Catalogo(tipo = "modalidad", nombre = "Tesis", mesesVigencia = 24, esResidencia = false)
        )
        assertEquals(24L, catalogoService.mesesVigenciaPorNombre("Tesis"))
    }

    @Test
    fun `nueva modalidad con flag esResidencia true es reconocida como residencia`() {
        catalogoRepository.save(
            Catalogo(tipo = "modalidad", nombre = "Residencia Industrial", mesesVigencia = 8, esResidencia = true)
        )
        assertTrue(catalogoService.esResidenciaPorNombre("Residencia Industrial"))
        assertEquals(8L, catalogoService.mesesVigenciaPorNombre("Residencia Industrial"))
    }

    @Test
    fun `nueva modalidad con flag esResidencia false NO es considerada residencia aunque contenga la palabra`() {
        catalogoRepository.save(
            Catalogo(tipo = "modalidad", nombre = "Residencia Comunitaria", mesesVigencia = 12, esResidencia = false)
        )
        assertFalse(catalogoService.esResidenciaPorNombre("Residencia Comunitaria"))
    }

    @Test
    fun `modalidad sin plazo en catalogo devuelve null`() {
        catalogoRepository.save(
            Catalogo(tipo = "modalidad", nombre = "CENEVAL", mesesVigencia = null, esResidencia = false)
        )
        assertNull(catalogoService.mesesVigenciaPorNombre("CENEVAL"))
    }

    @Test
    fun `modalidad desactivada cae al fallback`() {
        val guardada = catalogoRepository.save(
            Catalogo(tipo = "modalidad", nombre = "Tesis", mesesVigencia = 99, esResidencia = false)
        )
        assertEquals(99L, catalogoService.mesesVigenciaPorNombre("Tesis"))

        catalogoRepository.save(guardada.copy(activo = false))
        assertEquals(18L, catalogoService.mesesVigenciaPorNombre("Tesis"))
    }

    // ── Relación departamento ↔ carreras ──────────────────────────────────────

    @Test
    fun `departamento con carreras asignadas es consultable`() {
        catalogoRepository.save(
            Catalogo(
                tipo = "departamento",
                nombre = "Ingenierías",
                slug = "ingenierias",
                carreras = listOf("INGENIERIA EN AGRONOMÍA", "INGENIERIA FORESTAL"),
            )
        )
        val dept = catalogoService.departamentos().find { it.slug == "ingenierias" }
        assertEquals(2, dept?.carreras?.size)
        assertTrue(dept?.carreras?.contains("INGENIERIA EN AGRONOMÍA") == true)
    }

    @Test
    fun `slug inexistente no aparece en listado de departamentos`() {
        val dept = catalogoService.departamentos().find { it.slug == "slug_que_no_existe" }
        assertNull(dept)
    }

    @Test
    fun `inferir departamento por carrera mediante busqueda en lista`() {
        catalogoRepository.save(
            Catalogo(
                tipo = "departamento",
                nombre = "Ciencias Básicas",
                slug = "ciencias_basicas",
                carreras = listOf("LICENCIATURA EN BIOLOGÍA"),
            )
        )
        val nombre = catalogoService.departamentos()
            .find { d -> d.carreras.any { it.trim().equals("LICENCIATURA EN BIOLOGÍA", ignoreCase = true) } }
            ?.nombre
        assertEquals("Ciencias Básicas", nombre)
    }
}
