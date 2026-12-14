package com.duoc.seguridadcalidad;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;

/**
 * Carga los datos ficticios de src/test/resources/datos-prueba.sql antes de
 * cada prueba de la clase anotada (en UTF-8, para respetar tildes y ñ).
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Sql(scripts = "/datos-prueba.sql", config = @SqlConfig(encoding = "UTF-8"))
public @interface DatosDePrueba {
}
