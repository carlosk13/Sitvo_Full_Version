import { Component } from '@angular/core';
import { CommonModule, AsyncPipe } from '@angular/common';
import { Router } from '@angular/router';
import { HeaderComponent } from '../../layout/header/header.component';
import { CatalogoService, DepartamentoCatalogo } from '../../services/catalogo.service';

@Component({
  selector: 'app-departamento-academico-menu',
  standalone: true,
  imports: [CommonModule, AsyncPipe, HeaderComponent],
  template: `
    <div class="dep-acad-menu">
      <app-header [showNuevoButton]="false" [showAgregarUsuarioButton]="false" [showVolverInicioButton]="true" (volverInicioClick)="volver()"></app-header>
      <div class="contenido">
        <h1 class="titulo">Departamento académico</h1>
        <p class="subtitulo">Elige el área para ver pendientes, sinodales y expedientes.</p>
        <ng-container *ngIf="catalogoService.departamentos$ | async as deps">
          <div class="cards" *ngIf="deps.length; else sinDepartamentos">
            <button
              type="button"
              class="card"
              *ngFor="let dep of deps"
              (click)="irSegmento(dep)"
            >
              <div class="card-texto">
                <h2>{{ dep.nombre }}</h2>
                <p>{{ dep.carreras.length }} carrera{{ dep.carreras.length !== 1 ? 's' : '' }}</p>
              </div>
              <div class="card-icono" aria-hidden="true">
                <svg viewBox="0 0 24 24" class="card-icono-svg">
                  <path d="M4 21V8l8-5 8 5v13" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/>
                  <path d="M9 21V12h6v9" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/>
                </svg>
              </div>
            </button>
          </div>
          <ng-template #sinDepartamentos>
            <p class="sin-deps">No hay departamentos configurados. Agrégalos en <strong>Configuración de catálogos</strong>.</p>
          </ng-template>
        </ng-container>
      </div>
    </div>
  `,
  styles: [
    `
      .dep-acad-menu { min-height: 100vh; background: #f3f6fa; }
      .contenido { padding: 0.75rem 1.5rem 1.75rem; max-width: 1080px; margin: 0 auto; }
      .titulo { margin: 0 0 0.35rem; text-align: center; font-size: 1.85rem; font-weight: 700; color: #1f2937; }
      .subtitulo { margin: 0 0 1rem; text-align: center; font-size: 0.95rem; color: #4b5563; line-height: 1.4; }
      .cards { display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 0.9rem; }
      .card {
        border: 1px solid #a8c3e4; border-radius: 14px; background: #aecded;
        padding: 1rem 1rem 1.05rem; min-height: 120px; display: flex;
        align-items: center; justify-content: space-between; gap: 0.85rem;
        text-align: left; cursor: pointer; transition: transform 0.14s ease, box-shadow 0.14s ease;
      }
      .card:hover { transform: translateY(-1px); box-shadow: 0 8px 18px rgba(15,23,42,0.12); }
      .card-texto h2 { margin: 0 0 0.35rem; font-size: 1.25rem; font-weight: 650; color: #1f2937; }
      .card-texto p  { margin: 0; font-size: 0.88rem; color: #31445f; line-height: 1.35; }
      .card-icono {
        width: 72px; height: 72px; border-radius: 12px;
        background: rgba(255,255,255,0.86); display: flex;
        align-items: center; justify-content: center; color: #1f4c8f; flex-shrink: 0;
      }
      .card-icono-svg { width: 36px; height: 36px; }
      .sin-deps { text-align: center; color: #6b7280; margin-top: 2rem; font-size: 0.95rem; }
    `,
  ],
})
export class DepartamentoAcademicoMenuComponent {
  constructor(
    public readonly catalogoService: CatalogoService,
    private router: Router,
  ) {}

  volver(): void {
    this.router.navigate(['/home']);
  }

  irSegmento(dep: DepartamentoCatalogo): void {
    const slug = dep.slug ?? dep.nombre.toLowerCase().replace(/\s+/g, '_');
    const carreras = dep.carreras.join(',');
    this.router.navigate(['/home/revisiones'], {
      queryParams: { segmento: slug, carreras },
    });
  }
}
