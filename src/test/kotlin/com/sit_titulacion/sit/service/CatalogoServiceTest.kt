package com.sit_titulacion.sit.service

import com.sit_titulacion.sit.domain.Catalogo
import com.sit_titulacion.sit.repository.CatalogoRepository
import org.bson.types.ObjectId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class CatalogoServiceTest {

    @Autowired lateinit var catalogoService: CatalogoService
    @Autowired lateinit var catalogoRepository: CatalogoRepository

    @BeforeEach
    fun limpiar() {
        catalogoRepository.deleteAll()
    }

    // ── Fallback sin catálogo ─────────────────────────────────────────────────

    @Test
    fun `mesesVigencia devuelve 6 para residencia cuando catalogo esta vacio`() {
        assertEquals(6L, catalogoService.mesesVigenciaPorNombre("Residencia Profesional"))
    }

    @Test
    fun `mesesVigencia devuelve 18 para tesis cuando catalogo esta vacio`() {
        assertEquals(18L, catalogoService.mesesVigenciaPorNombre("Tesis"))
    }

    @Test
    fun `mesesVigencia devuelve null para CENEVAL cuando catalogo esta vacio`() {
        assertNull(catalogoService.mesesVigenciaPorNombre("CENEVAL"))
    }

    @Test
    fun `esResidencia devuelve true para Residencia Profesional cuando catalogo esta vacio`() {
        assertTrue(catalogoService.esResidenciaPorNombre("Residencia Profesional"))
    }

    @Test
    fun `esResidencia devuelve false para Tesis cuando catalogo esta vacio`() {
        assertFalse(catalogoService.esResidenciaPorNombre("Tesis"))
    }

    // ── Con catálogo poblado ──────────────────────────────────────────────────

    @Test
    fun `mesesVigencia usa valor del catalogo cuando existe`() {
        catalogoRepository.save(
            Catalogo(tipo = "modalidad", nombre = "Modalidad Personalizada", mesesVigencia = 24, esResidencia = false)
        )
        assertEquals(24L, catalogoService.mesesVigenciaPorNombre("Modalidad Personalizada"))
    }

    @Test
    fun `mesesVigencia es insensible a mayusculas`() {
        catalogoRepository.save(
            Catalogo(tipo = "modalidad", nombre = "Residencia Profesional", mesesVigencia = 6, esResidencia = true)
        )
        assertEquals(6L, catalogoService.mesesVigenciaPorNombre("residencia profesional"))
        assertEquals(6L, catalogoService.mesesVigenciaPorNombre("RESIDENCIA PROFESIONAL"))
    }

    @Test
    fun `esResidencia usa flag del catalogo cuando existe`() {
        catalogoRepository.save(
            Catalogo(tipo = "modalidad", nombre = "Modalidad Nueva", mesesVigencia = 6, esResidencia = true)
        )
        assertTrue(catalogoService.esResidenciaPorNombre("Modalidad Nueva"))
    }

    @Test
    fun `mesesVigencia devuelve null si modalidad tiene mesesVigencia null en catalogo`() {
        catalogoRepository.save(
            Catalogo(tipo = "modalidad", nombre = "Sin Plazo", mesesVigencia = null, esResidencia = false)
        )
        assertNull(catalogoService.mesesVigenciaPorNombre("Sin Plazo"))
    }

    // ── CRUD básico ───────────────────────────────────────────────────────────

    @Test
    fun `crear carrera nueva aparece en listado activo`() {
        catalogoService.crear(CatalogoRequest(tipo = "carrera", nombre = "INGENIERIA DE PRUEBA"))
        assertTrue(catalogoService.carreras().contains("INGENIERIA DE PRUEBA"))
    }

    @Test
    fun `crear modalidad con campos especificos se almacena correctamente`() {
        val resultado = catalogoService.crear(
            CatalogoRequest(tipo = "modalidad", nombre = "Prueba Modalidad", mesesVigencia = 9, esResidencia = false)
        )
        assertTrue(resultado.isSuccess)
        val item = resultado.getOrThrow()
        assertEquals(9, item.mesesVigencia)
        assertFalse(item.esResidencia)
    }

    @Test
    fun `crear departamento con carreras se almacena correctamente`() {
        val resultado = catalogoService.crear(
            CatalogoRequest(
                tipo = "departamento",
                nombre = "Depto Prueba",
                slug = "depto_prueba",
                carreras = listOf("CARRERA A", "CARRERA B"),
            )
        )
        assertTrue(resultado.isSuccess)
        val depts = catalogoService.departamentos()
        val dept = depts.find { it.slug == "depto_prueba" }
        assertEquals(2, dept?.carreras?.size)
        assertTrue(dept?.carreras?.contains("CARRERA A") == true)
    }

    @Test
    fun `crear item duplicado devuelve failure`() {
        val request = CatalogoRequest(tipo = "carrera", nombre = "CARRERA DUPLICADA")
        catalogoService.crear(request)
        val segundo = catalogoService.crear(request)
        assertTrue(segundo.isFailure)
        assertTrue(segundo.exceptionOrNull()?.message?.contains("ya existe", ignoreCase = true) == true)
    }

    @Test
    fun `desactivar item lo excluye del listado activo`() {
        val creado = catalogoService.crear(CatalogoRequest(tipo = "nivel", nombre = "Nivel Prueba")).getOrThrow()
        catalogoService.desactivar(ObjectId(creado.id))
        assertFalse(catalogoService.niveles().contains("Nivel Prueba"))
    }

    @Test
    fun `activar item vuelve a aparecer en listado activo`() {
        val creado = catalogoService.crear(CatalogoRequest(tipo = "nivel", nombre = "Nivel Reactivado")).getOrThrow()
        val oid = ObjectId(creado.id)
        catalogoService.desactivar(oid)
        assertFalse(catalogoService.niveles().contains("Nivel Reactivado"))
        catalogoService.activar(oid)
        assertTrue(catalogoService.niveles().contains("Nivel Reactivado"))
    }

    @Test
    fun `actualizar nombre se refleja en el listado`() {
        val creado = catalogoService.crear(CatalogoRequest(tipo = "nivel", nombre = "Nombre Viejo")).getOrThrow()
        catalogoService.actualizar(ObjectId(creado.id), CatalogoRequest(tipo = "nivel", nombre = "Nombre Nuevo"))
        assertFalse(catalogoService.niveles().contains("Nombre Viejo"))
        assertTrue(catalogoService.niveles().contains("Nombre Nuevo"))
    }

    @Test
    fun `tipo invalido devuelve failure`() {
        assertTrue(catalogoService.crear(CatalogoRequest(tipo = "tipo_inexistente", nombre = "X")).isFailure)
    }

    @Test
    fun `nombre vacio devuelve failure`() {
        assertTrue(catalogoService.crear(CatalogoRequest(tipo = "carrera", nombre = "   ")).isFailure)
    }

    @Test
    fun `departamento es consultable por slug via departamentos()`() {
        catalogoRepository.save(
            Catalogo(tipo = "departamento", nombre = "Ingeniería", slug = "ingenierias", carreras = listOf("CARRERA X"))
        )
        val dept = catalogoService.departamentos().find { it.slug == "ingenierias" }
        assertEquals("Ingeniería", dept?.nombre)
        assertTrue(dept?.carreras?.contains("CARRERA X") == true)
    }

    @Test
    fun `slug inexistente no aparece en departamentos activos`() {
        val dept = catalogoService.departamentos().find { it.slug == "slug_que_no_existe" }
        assertNull(dept)
    }
}
