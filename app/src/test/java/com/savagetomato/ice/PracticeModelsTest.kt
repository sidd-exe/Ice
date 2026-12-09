package com.savagetomato.ice

import com.savagetomato.ice.domain.model.AcCategory
import com.savagetomato.ice.domain.model.CfCategory
import com.savagetomato.ice.domain.model.classifyAtCoderCategory
import com.savagetomato.ice.domain.model.classifyCodeforcesCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class PracticeModelsTest {
    @Test
    fun classifyCodeforcesCategories() {
        assertEquals(CfCategory.DIV_1_2, classifyCodeforcesCategory("Codeforces Round 950 (Div. 1 + Div. 2)"))
        assertEquals(CfCategory.EDUCATIONAL, classifyCodeforcesCategory("Educational Codeforces Round 166 (Rated for Div. 2)"))
        assertEquals(CfCategory.GLOBAL, classifyCodeforcesCategory("Codeforces Global Round 26"))
        assertEquals(CfCategory.DIV_1, classifyCodeforcesCategory("Codeforces Round 949 (Div. 1)"))
        assertEquals(CfCategory.DIV_2, classifyCodeforcesCategory("Codeforces Round 948 (Div. 2)"))
        assertEquals(CfCategory.DIV_3, classifyCodeforcesCategory("Codeforces Round 950 (Div. 3)"))
        assertEquals(CfCategory.DIV_4, classifyCodeforcesCategory("Codeforces Round 952 (Div. 4)"))
        assertEquals(CfCategory.OTHER, classifyCodeforcesCategory("Kotlin Heroes: Episode 10"))
    }

    @Test
    fun classifyAtCoderCategories() {
        assertEquals(AcCategory.ABC, classifyAtCoderCategory("abc350", "~ 1999", "AtCoder Beginner Contest 350"))
        assertEquals(AcCategory.ARC, classifyAtCoderCategory("arc175", "~ 2799", "AtCoder Regular Contest 175"))
        assertEquals(AcCategory.AGC, classifyAtCoderCategory("agc066", "1200 -", "AtCoder Grand Contest 066"))
        assertEquals(AcCategory.ABC_LIKE, classifyAtCoderCategory("aising2020", "~ 1999", "AIsing Programming Contest 2020"))
        assertEquals(AcCategory.ARC_LIKE, classifyAtCoderCategory("keyence2021", "~ 2799", "KEYENCE Programming Contest 2021"))
        assertEquals(AcCategory.AGC_LIKE, classifyAtCoderCategory("codefestival2016", "All", "CODE FESTIVAL 2016"))
        assertEquals(AcCategory.OTHER, classifyAtCoderCategory("typical90", "-", "Typical 90"))
    }
}
