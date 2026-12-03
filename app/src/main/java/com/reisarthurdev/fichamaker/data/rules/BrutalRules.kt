package com.reisarthurdev.fichamaker.data.rules

import com.reisarthurdev.fichamaker.data.model.BrutalAttribute
import com.reisarthurdev.fichamaker.data.model.BrutalAttribute.AGILIDADE
import com.reisarthurdev.fichamaker.data.model.BrutalAttribute.ASTUCIA
import com.reisarthurdev.fichamaker.data.model.BrutalAttribute.CARISMA
import com.reisarthurdev.fichamaker.data.model.BrutalAttribute.FORCA
import com.reisarthurdev.fichamaker.data.model.BrutalAttribute.VIGOR
import com.reisarthurdev.fichamaker.data.model.BrutalSheet

/*
 * Regras de Brutal RPG (playtest), resumidas para a ficha. Os textos das habilidades são
 * resumos curtos, não cópias do livro.
 */

/** Habilidade de arquétipo. [scar] = Cicatriz de Sobrevivente (só depois de sobreviver a um thriller). */
data class BrutalAbility(val name: String, val summary: String, val scar: Boolean = false)

data class BrutalArchetype(
    val id: String,
    val name: String,
    val tagline: String,
    val specialties: List<BrutalAttribute>,
    /** Posição na iniciativa dos encontros (1 = age primeiro). */
    val initiative: Int,
    val abilities: List<BrutalAbility>,
)

/** Vantagem comprada com Pontos de Tensão fora de encontros. [cost] null = valor livre. */
data class BrutalAdvantage(
    val name: String,
    val cost: Int?,
    val summary: String,
    /** Especialidade exigida (null = qualquer sobrevivente). */
    val specialty: BrutalAttribute? = null,
)

data class BrutalAction(val name: String, val summary: String)

object BrutalRules {
    const val MAX_DICE = 6
    const val MAX_TENSION = 10
    const val DEADLY_WOUND = 6
    const val MAX_SEQUELA = 5

    val archetypes = listOf(
        BrutalArchetype(
            "atleta", "Atleta", "Vive testando os limites do corpo.", listOf(AGILIDADE, FORCA), 2,
            listOf(
                BrutalAbility("Home Run!", "1×/encontro: compra uma vantagem mesmo durante o encontro."),
                BrutalAbility("Eu Aguento!", "1×/encontro: troca o valor de uma rolagem pelo do dado marcador."),
                BrutalAbility("Não Foi Nada!", "1×/cena: ignora uma qualidade desfavorável do ambiente."),
                BrutalAbility("Você Consegue!", "Ao escapar de um encontro, outra sobrevivente ganha 1 dado de fuga."),
                BrutalAbility("Sempre Me Superando", "1×/encontro: não aumenta a sequela ao ser ferido."),
                BrutalAbility("Hora de Revanche!", "1×/encontro: gasta um dado para fazer duas ações no turno.", scar = true),
            ),
        ),
        BrutalArchetype(
            "cetica", "Cética", "Duvida do perigo até o último segundo.", listOf(ASTUCIA, VIGOR), 8,
            listOf(
                BrutalAbility("Impossível!", "Re-rola todo teste de susto uma vez."),
                BrutalAbility("Deve Ter uma Explicação!", "1×/sessão, fora de encontro: descobre quantos dados o assassino tem."),
                BrutalAbility("Talvez Eu Estivesse Errado…", "Tirou 6 num teste de susto: no início do encontro, um dado vira dado de fuga."),
                BrutalAbility("Só Pode Ser Isso!", "1×/encontro, após cair numa armadilha: descobre quantos caminhos-armadilha restam."),
                BrutalAbility("Não É Tão Ruim!", "As 3 primeiras falhas num ritual viram qualidades neutras."),
                BrutalAbility("Faz Direito!", "1×/encontro: cede a ação a um aliado; os dois ganham um dado.", scar = true),
            ),
        ),
        BrutalArchetype(
            "esbelto", "Esbelto", "Bonito demais pra morrer.", listOf(CARISMA, VIGOR), 4,
            listOf(
                BrutalAbility("Não Perco a Pose!", "1×/encontro: re-rola os dados ao Vazar Dali."),
                BrutalAbility("Eu Sou o Melhor!", "Ganha 1 PT ao tirar 6 nos dados."),
                BrutalAbility("Tira Ele de Mim!", "1×/encontro: ao receber Ajudar Alguém, ganha +1 dado do descarte."),
                BrutalAbility("Olhos em Mim!", "1×/sessão: o assassino foca em você; se Ferir, ganha PT igual ao resultado."),
                BrutalAbility("Nasci Virada pra Lua!", "Dado extra no Rito de Iniciação sem sacrificar um seu."),
                BrutalAbility("Sei Que Sou Demais!", "1×/encontro: gasta 4 PT para dar +2 PT a cada outro jogador.", scar = true),
            ),
        ),
        BrutalArchetype(
            "heroi", "Herói", "Corajoso, conveniente e com sorte.", listOf(ASTUCIA, FORCA), 1,
            listOf(
                BrutalAbility("Até o Fim!", "Ao Arriscar Tudo por si, mantém um dado na mão."),
                BrutalAbility("Vai na Fé!", "1×/sessão: dados doados com Ajudar Alguém viram dados de fuga."),
                BrutalAbility("Tudo por Você!", "Ao Arriscar Tudo para salvar outra sobrevivente, descarta só metade dos dados."),
                BrutalAbility("Segue o Pai!", "Aliados no mesmo caminho que você em suspense têm −1 de dificuldade."),
                BrutalAbility("Eu Te Protejo!", "No encontro, cancela uma qualidade desfavorável de um aliado; seus testes viram complexos."),
                BrutalAbility("Já Se Esqueceu de Mim?", "Fica na iniciativa após escapar e pode passar dados de fuga a outras.", scar = true),
            ),
        ),
        BrutalArchetype(
            "nerd", "Nerd", "Cabeça enfiada nos livros.", listOf(ASTUCIA, AGILIDADE), 6,
            listOf(
                BrutalAbility("Deixa Comigo!", "1×/encontro: reduz em 1 o custo de uma vantagem de alguém do grupo."),
                BrutalAbility("Eu Tenho uma Teoria!", "1×/sessão: a Diretora anuncia a próxima ação do assassino."),
                BrutalAbility("Prevejo Tramoias!", "1×/cena de suspense: ao Observar, descobre o resultado de um caminho sem ativá-lo."),
                BrutalAbility("Eu Sei um Atalho!", "1×/sessão: descobre quantos dados de fuga são precisos para escapar."),
                BrutalAbility("Você Não Vai Querer Saber!", "1×/sessão: faz uma Oferenda durante o jogo."),
                BrutalAbility("Eu Sei o Seu Poder de Luta!", "1×/sessão, no encontro: gasta o turno para saber os dados do assassino.", scar = true),
            ),
        ),
        BrutalArchetype(
            "inocente", "Inocente", "Boa pessoa que não merece isso.", listOf(ASTUCIA, CARISMA), 5,
            listOf(
                BrutalAbility("Me Ajudem!", "1×/sessão: quem usa Ajudar Alguém em você não perde os dados doados."),
                BrutalAbility("Eu Não Quero Morrer!", "Último no ambiente com o assassino: Arrisca Tudo e mantém os dados."),
                BrutalAbility("Não Mereço Isso!", "1×/sessão: ignora uma habilidade especial do assassino."),
                BrutalAbility("Se Fosse uma Cobra!", "Sempre ativa armadilhas primeiro, mas a primeira da cena não tem efeito."),
                BrutalAbility("Foi Sorte de Principiante!", "No ritual, re-rola oferendas falhas até duas vezes."),
                BrutalAbility("Pureza de Espírito", "1×/sessão: descarta um dado marcador e ganha o valor dele em dados.", scar = true),
            ),
        ),
        BrutalArchetype(
            "relaxado", "Relaxado", "Com a cabeça em outro lugar.", listOf(CARISMA, AGILIDADE), 7,
            listOf(
                BrutalAbility("Uh? Quê?", "1×/encontro: ignora um teste de susto."),
                BrutalAbility("Olé!", "1×/encontro: ao ser ferido, re-rola o dado marcador."),
                BrutalAbility("Posso Até Tentar!", "1×/encontro: compra vantagem de outra especialidade passando num teste dela."),
                BrutalAbility("Uni-Duni-Tê!", "1º turno de suspense: escolhe dois caminhos; sem armadilha, repete."),
                BrutalAbility("Minha Nossa!", "1×/sessão: força um teste de susto em si e ativa uma qualidade favorável."),
                BrutalAbility("Já Estou Acostumado!", "Choque de Realidade custa 5 PT.", scar = true),
            ),
        ),
        BrutalArchetype(
            "valentona", "Valentona", "Parece babaca, mas você quer ela do seu lado.", listOf(FORCA, VIGOR), 3,
            listOf(
                BrutalAbility("Daqui Ninguém Me Tira!", "1×/sessão: não sacrifica nem descarta dados numa rolagem."),
                BrutalAbility("Eu Não Tenho Medo de Você!", "1×/encontro: descarta um dado de fuga para tirar um dado do assassino."),
                BrutalAbility("Me Passa o Que É Seu!", "1×/encontro: usa a ação para roubar um dado de fuga de alguém."),
                BrutalAbility("O Que Não Me Mata…", "Ao cair numa armadilha, ganha 2 PT."),
                BrutalAbility("Nem Fodendo", "1×/sessão: impede uma qualidade negativa do cenário pelo resto da cena."),
                BrutalAbility("Você Vai Sentir Essa Amanhã!", "Partir para Cima pode ser complexo: 2 sucessos tiram mais dados do assassino.", scar = true),
            ),
        ),
    )

    val advantages = listOf(
        BrutalAdvantage("Cuidar de Feridas", null, "1 PT por ponto de ferida curado (até a sequela). 1×/encontro."),
        BrutalAdvantage("Tomar Jeito", 3, "Recupera uma especialidade incapacitada."),
        BrutalAdvantage("Choque de Realidade", 6, "+1 dado na pilha (máx. 6)."),
        BrutalAdvantage("Adrenalina", 2, "Próxima ferida −1. 1×/encontro.", VIGOR),
        BrutalAdvantage("Caçar Recursos", 3, "Ganha um recurso novo.", ASTUCIA),
        BrutalAdvantage("Preparar para a Próxima", 3, "+1 dado de fuga no próximo Vazar Dali. 1×/encontro.", AGILIDADE),
        BrutalAdvantage("Ele Não Espera por Mim", 3, "Sucesso garantido no próximo Partir para Cima. 1×/encontro.", FORCA),
        BrutalAdvantage("Ombro Amigo", null, "Passa PT seus para outra sobrevivente. 1×/encontro.", CARISMA),
    )

    val encounterActions = listOf(
        BrutalAction("Vazar Dali", "Agilidade: cada sucesso vira dado de fuga; 6 vale dois."),
        BrutalAction("Recuperar o Fôlego", "+1 dado comum."),
        BrutalAction("Partir para Cima", "Força: com sucesso o assassino perde 1 dado."),
        BrutalAction("Ajudar Alguém", "Atributo à escolha: sucessos vão para outra sobrevivente; falhas não se perdem."),
        BrutalAction("Distrair", "Astúcia complexo: Matar custa +1 dado ao assassino."),
        BrutalAction("Arriscar Tudo", "Perde todos os dados e foge na hora. 1×/sessão, nunca sendo o último."),
    )

    fun archetype(id: String) = archetypes.firstOrNull { it.id == id } ?: archetypes.first()
}

/** Valores derivados da ficha de Brutal. */
class BrutalStats(val sheet: BrutalSheet) {
    val archetype = BrutalRules.archetype(sheet.archetypeId)

    /** Especialidades ativas (as incapacitadas não reduzem a dificuldade). */
    fun hasSpecialty(attribute: BrutalAttribute) =
        attribute in archetype.specialties && attribute !in sheet.incapacitated

    /** Dificuldade padrão do teste: 4, ou 3 com especialidade. */
    fun difficulty(attribute: BrutalAttribute) = if (hasSpecialty(attribute)) 3 else 4

    val dead: Boolean get() = sheet.wound >= BrutalRules.DEADLY_WOUND

    /** Choque de Realidade sai por 5 PT com "Já Estou Acostumado!". */
    fun cost(advantage: BrutalAdvantage): Int? =
        if (advantage.name == "Choque de Realidade" && "Já Estou Acostumado!" in sheet.abilities) 5 else advantage.cost

    /** Pode comprar: tem a especialidade (ou nenhuma é exigida) e PT suficiente. */
    fun canBuy(advantage: BrutalAdvantage): Boolean {
        val specialtyOk = advantage.specialty == null || hasSpecialty(advantage.specialty)
        return specialtyOk && (cost(advantage) ?: 1) <= sheet.tension
    }
}
