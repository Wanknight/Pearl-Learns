package com.example.myapp.coursepackage

import com.example.myapp.tpr.lesson.LessonModality
import com.example.myapp.tpr.lesson.LessonSegmentType
import org.junit.Assert.assertEquals
import org.junit.Test

class CoursePackageParserTest {

    @Test
    fun parse_multiSubjectCoursePackage_parsesWeeksDaysAndModalities() {
        val json = """
            {
              "schemaVersion": 1,
              "packageId": "openmaic_focus_01",
              "subjectId": "focus",
              "subjectName": "专注力训练",
              "stageId": "F1",
              "stageName": "基础专注期",
              "strategyType": "INTERACTIVE",
              "weeks": [
                {
                  "weekNumber": 1,
                  "title": "第1周：视觉追踪",
                  "coreGoal": "提升2分钟持续注视能力",
                  "days": [
                    {
                      "dayNumber": 1,
                      "title": "小动物捉迷藏",
                      "steps": [
                        {
                          "stepType": "FOCUS_TIMER",
                          "modality": "TIMER_TASK",
                          "title": "60秒专注找一找",
                          "payloadJson": "{\"seconds\":60}"
                        },
                        {
                          "stepType": "QUIZ",
                          "modality": "INTERACTIVE_CHOICE",
                          "title": "选出小鸭子",
                          "mediaPath": "audio/test.mp3",
                          "startMs": 1000,
                          "endMs": 5000
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val spec = CoursePackageParser.parse(json)
        assertEquals("openmaic_focus_01", spec.packageId)
        assertEquals("focus", spec.subjectId)
        assertEquals(1, spec.weeks.size)
        val day = spec.weeks[0].days[0]
        assertEquals(2, day.steps.size)
        assertEquals(LessonSegmentType.FOCUS_TIMER, day.steps[0].stepType)
        assertEquals(LessonModality.TIMER_TASK, day.steps[0].modality)
        assertEquals(LessonModality.INTERACTIVE_CHOICE, day.steps[1].modality)
        assertEquals(1000L, day.steps[1].startMs)
        assertEquals(5000L, day.steps[1].endMs)
    }
}
