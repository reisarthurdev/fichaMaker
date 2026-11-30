package com.reisarthurdev.fichamaker.ui.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween

/** Duração única para todas as transições do app, assim tudo tem o mesmo "peso". */
private const val SLIDE_DURATION_MS = 300

private fun <T> slideSpec() = tween<T>(SLIDE_DURATION_MS, easing = FastOutSlowInEasing)

/** Conteúdo entrando deslizando na [direction] (Left = vem da direita indo pra esquerda). */
fun <S> AnimatedContentTransitionScope<S>.slideIn(direction: SlideDirection): EnterTransition =
    slideIntoContainer(direction, slideSpec())

/** Conteúdo saindo deslizando na [direction]. */
fun <S> AnimatedContentTransitionScope<S>.slideOut(direction: SlideDirection): ExitTransition =
    slideOutOfContainer(direction, slideSpec())
