package io.github.imsantidev.mypockets.category.service.impl;

import java.util.List;
import java.util.Map;

/**
 * Categories that every new user receives. They are copied to the user, who can change them freely.
 */
final class DefaultCategories {

    /**
     * Subcategory names by category name.
     */
    static final Map<String, List<String>> SUBCATEGORIES_BY_CATEGORY = Map.of(
            "Comida", List.of("Mercado", "Restaurantes", "Domicilios"),
            "Transporte", List.of("Transporte público", "Gasolina", "Taxi y apps"),
            "Hogar", List.of("Arriendo", "Servicios", "Internet y celular"),
            "Lujo", List.of("Salidas", "Suscripciones", "Viajes"),
            "Compras", List.of("Ropa", "Tecnología"),
            "Finanzas", List.of("Intereses", "Impuestos"),
            "Ingresos", List.of("Salario", "Trabajos extra"),
            "Otros", List.of("Otros"));

    private DefaultCategories() {
    }
}
