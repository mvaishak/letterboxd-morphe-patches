package app.template.patches.letterboxd

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import org.w3c.dom.Element
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction

private const val REVIEW_HOOK = "Lapp/template/extension/reviews/ReviewFilter;"
private const val FRAGMENT = "Landroidx/fragment/app/Fragment;"
private const val LIST = "Ljava/util/List;"
private const val EVENT = "Lcom/letterboxd/letterboxd/ui/fragments/member/ListLoaderViewEvent;"

private val detailedReviewsResources = resourcePatch {
    execute {
        document("AndroidManifest.xml").use { document ->
            val activities = document.getElementsByTagName("activity")
            val native = (0 until activities.length).map { activities.item(it) as Element }.single {
                it.getAttribute("android:name") ==
                    "com.letterboxd.letterboxd.ui.activities.filter.FilterActivity"
            }
            val settings = native.cloneNode(false) as Element
            settings.setAttribute("android:name",
                "app.template.extension.reviews.ReviewFilterSettingsActivity")
            settings.setAttribute("android:exported", "false")
            native.parentNode.appendChild(settings)
        }
    }
}

@Suppress("unused")
val detailedReviewsPatch = bytecodePatch(
    name = "Detailed reviews only",
    description = "Filter full film and member review lists by word count, sentence count, or both, with live controls and pagination.",
    default = false,
) {
    compatibleWith(Compatibility(
        name = "Letterboxd", packageName = "com.letterboxd.letterboxd", apkFileType = ApkFileType.APK,
        targets = listOf(AppTarget(version = "3.6.14"), AppTarget(version = "3.6.15")),
    ))
    dependsOn(modSettingsPatch, detailedReviewsResources)
    execute {
        for ((screen, observer) in listOf(
            "film/FilmReviewsFragment" to "onViewCreated\$lambda\$0",
            "member/MemberReviewsFragment" to "onViewCreated\$lambda\$1",
        )) {
            val owner = "Lcom/letterboxd/letterboxd/ui/fragments/$screen;"
            val callback = Fingerprint(definingClass = owner, name = observer,
                parameters = listOf(owner, EVENT), returnType = "Lkotlin/Unit;").method
            val instructions = callback.implementation!!.instructions.toList()
            val reads = instructions.indices.filter { i ->
                val ref = (instructions[i] as? ReferenceInstruction)?.reference?.toString()
                ref?.startsWith("Lcom/letterboxd/letterboxd/ui/fragments/member/ListLoader") == true &&
                    ref.endsWith("->getItems()$LIST")
            }
            val expectedReads = if (screen.startsWith("film/")) 4 else 6
            check(reads.size == expectedReads) { "Expected $expectedReads review snapshot reads in $owner, found ${reads.size}" }
            for (index in reads.asReversed()) {
                check(instructions[index + 1].opcode == Opcode.MOVE_RESULT_OBJECT)
                val register = (instructions[index + 1] as OneRegisterInstruction).registerA
                // p0 remains the fragment until each branch has consumed its list snapshot.
                callback.addInstructions(index + 2, """
                    invoke-static {p0, v$register}, $REVIEW_HOOK->filter($FRAGMENT$LIST)$LIST
                    move-result-object v$register
                """.trimIndent())
            }
            callback.addInstruction(0, "invoke-static {p0, p1}, $REVIEW_HOOK->event(${FRAGMENT}Ljava/lang/Object;)V")
            val created = Fingerprint(definingClass = owner, name = "onViewCreated", returnType = "V",
                parameters = listOf("Landroid/view/View;", "Landroid/os/Bundle;")).method
            val returns = created.implementation!!.instructions.toList().indices.filter {
                created.implementation!!.instructions[it].opcode == Opcode.RETURN_VOID
            }
            for (index in returns.asReversed()) {
                created.addInstruction(index, "invoke-static {p0, p1}, $REVIEW_HOOK->screen(${FRAGMENT}Landroid/view/View;)V")
            }
        }
        val host = Fingerprint(
            definingClass = "Lcom/letterboxd/letterboxd/ui/fragments/navigation/FilterNavHostFragment;",
            name = "onCreate", returnType = "V", parameters = listOf("Landroid/os/Bundle;"),
        ).method
        val graphCalls = host.implementation!!.instructions.toList().withIndex().filter { (_, instruction) ->
            (instruction as? ReferenceInstruction)?.reference?.toString() ==
                "Landroidx/navigation/NavController;->setGraph(Landroidx/navigation/NavGraph;)V"
        }
        check(graphCalls.size == 1) { "Expected one native filter graph installation" }
        val graphCall = graphCalls.single()
        val registers = graphCall.value as FiveRegisterInstruction
        host.addInstruction(graphCall.index,
            "invoke-static {v${registers.registerC}, v${registers.registerD}}, Lapp/template/extension/reviews/ReviewFilterPage;->register(Landroidx/navigation/NavController;Landroidx/navigation/NavGraph;)V")
        val filters = Fingerprint(
            definingClass = "Lcom/letterboxd/letterboxd/ui/fragments/filters/FilterFragment;",
            name = "onViewCreated", returnType = "V",
            parameters = listOf("Landroid/view/View;", "Landroid/os/Bundle;"),
        ).method
        // Preserve the original View parameter before stock code reuses p1 for its binding.
        // The extension defers attachment until the host has finished configuring its views.
        filters.addInstruction(0, "invoke-static {p0, p1}, $REVIEW_HOOK->filters(${FRAGMENT}Landroid/view/View;)V")
        LetterboxdApplicationOnCreateFingerprint.method.addInstruction(0, "invoke-static {}, $REVIEW_HOOK->enable()V")
    }
}
