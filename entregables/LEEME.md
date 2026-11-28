# Entrega Laboratorio 08

Rodrigo Alonso Figueroa Salas (20202926)

1. Informe: `Informe_L08.pdf`
2. Proyecto: la raíz del repositorio. El historial de commits tiene un commit por parte y uno por cada refactoring de la Parte E. `mvn test` termina en BUILD SUCCESS (130 pruebas).
3. Capturas de JaCoCo y PIT: carpeta `capturas/`

| Captura | Punto |
|---|---|
| `A2_grafo_flujo.png` | A2 |
| `A6_jacoco_*.png` | A6, cobertura de ramas de PoliticaCancelacion |
| `D1_jacoco_*_antes.png` | D1 |
| `D3_pit_CalculadoraPrecio_antes*.png` y `D3_pit_CalculadoraPrecio_despues*.png` | D3 |
| `D5_pit_app_*.png` | D5 |
| `E5_pit_reportes_antes.png` y `E5_pit_reportes_despues.png` | E5 |

Pruebas que evidencian defectos: `mvn test -Dexcluir.grupos=ninguno -Dgroups=defecto`
