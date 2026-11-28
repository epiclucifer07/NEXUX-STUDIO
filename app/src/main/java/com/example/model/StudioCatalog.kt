package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*

object StudioCatalog {

    val TEMPLATES: List<StudioTemplate> = listOf(
        StudioTemplate(
            id = "tpl_report",
            title = "Executive Project Report",
            categoryLabel = "Reports",
            extension = "MD",
            targetTab = StudioTab.DOCUMENTS,
            description = "Structured report with summary, findings, and next steps.",
            starterContent = """
                # Project Status Report
                **Author:** Studio Member  
                **Date:** Local Draft
                
                ## 1. Executive Summary
                Write a concise two-sentence summary of progress and outcomes.
                
                ## 2. Key Milestones
                - [x] Research & local asset gathering
                - [ ] Final review & export to PDF
                
                ## 3. Next Steps
                Outline owners and target completion dates below.
            """.trimIndent()
        ),
        StudioTemplate(
            id = "tpl_assignment",
            title = "School Assignment",
            categoryLabel = "School",
            extension = "DOCX",
            targetTab = StudioTab.DOCUMENTS,
            description = "Clean essay & citation layout ready for export to PDF.",
            starterContent = """
                Title: Modern Renewable Energy Systems
                Student Name: ______________________
                Course: Environmental Science
                
                Introduction
                Begin with your thesis statement and core research question.
                
                Body Paragraph 1
                Present supporting evidence, measurements, and analysis.
                
                Conclusion
                Summarize key findings and future implications.
            """.trimIndent()
        ),
        StudioTemplate(
            id = "tpl_resume",
            title = "Minimalist Resume",
            categoryLabel = "Resumes",
            extension = "MD",
            targetTab = StudioTab.DOCUMENTS,
            description = "Crisp one-page CV with experience, skills, and education.",
            starterContent = """
                # Alex Rivera
                Product Designer & Developer • Local Portfolio
                
                ## Experience
                **Senior Creator — Digital Studio (2023–Present)**
                - Built accessible mobile and desktop workflows for 50k+ creators.
                
                ## Skills
                UI Design, Kotlin, Jetpack Compose, Data Analysis, Video Editing
                
                ## Education
                B.S. Computer Science
            """.trimIndent()
        ),
        StudioTemplate(
            id = "tpl_budget",
            title = "Monthly Budget Tracker",
            categoryLabel = "Spreadsheets",
            extension = "CSV",
            targetTab = StudioTab.SHEETS,
            description = "Pre-wired CSV sheet with live =SUM() and =AVG() formulas.",
            starterContent = """
                Category,Planned,Actual,Remaining
                Housing,1200,1200,=B2-C2
                Groceries,450,390,=B3-C3
                Utilities,180,165,=B4-C4
                Transport,150,120,=B5-C5
                Total,=SUM(B2:B5),=SUM(C2:C5),=SUM(D2:D5)
            """.trimIndent()
        ),
        StudioTemplate(
            id = "tpl_pitch",
            title = "Startup Pitch Deck",
            categoryLabel = "Presentations",
            extension = "PPTX",
            targetTab = StudioTab.SLIDES,
            description = "4-slide deck with problem, solution, traction, and roadmap.",
            starterContent = """
                [
                  {"id":"p1","title":"Product Vision","body":"Solve one painful workflow 10x faster—completely offline.","notes":"Opening hook","themeColorHex":4280167998},
                  {"id":"p2","title":"The Problem","body":"• Existing tools are cluttered\n• Cloud lock-in slows teams down","notes":"Describe user pain","themeColorHex":4281214034},
                  {"id":"p3","title":"Our Solution","body":"• Unified multi-tab workspace\n• Beginner-friendly controls","notes":"Show live demo","themeColorHex":4279973198},
                  {"id":"p4","title":"Next Milestones","body":"Q1: Beta Launch\nQ2: Custom Plugins\nQ3: Team Templates","notes":"Close with Q&A","themeColorHex":4280624448}
                ]
            """.trimIndent()
        ),
        StudioTemplate(
            id = "tpl_poster",
            title = "Swiss Studio Poster",
            categoryLabel = "Posters",
            extension = "PNG",
            targetTab = StudioTab.PHOTOS,
            description = "High-contrast graphic poster ready for crop, filter, and export.",
            starterContent = "POSTER_ASSET"
        ),
        StudioTemplate(
            id = "tpl_social",
            title = "Social Story Graphic",
            categoryLabel = "Social",
            extension = "PNG",
            targetTab = StudioTab.PHOTOS,
            description = "Square 1:1 graphic layout ready for captions and color grading.",
            starterContent = "POSTER_ASSET"
        ),
        StudioTemplate(
            id = "tpl_video_storyboard",
            title = "Video Cut Storyboard",
            categoryLabel = "Video",
            extension = "MD",
            targetTab = StudioTab.DOCUMENTS,
            description = "Scene-by-scene shot list for MP4/MOV/WEBM editing.",
            starterContent = """
                # Video Edit Plan (MP4 / 16:9)
                - **00:00 - 00:05**: Intro Title Card + Crossfade
                - **00:05 - 00:25**: Main Feature Walkthrough + Captions
                - **00:25 - 00:35**: Closing Callout + Audio Fade Out
            """.trimIndent()
        )
    )

    val TOOLS: List<StudioToolItem> = listOf(
        StudioToolItem("img_compress", "Image Compressor", "Shrink JPG/PNG/WEBP size cleanly", Icons.Rounded.Compress, "Photos"),
        StudioToolItem("pdf_compress", "PDF Compressor", "Reduce PDF size for easy sharing", Icons.Rounded.PictureAsPdf, "PDF"),
        StudioToolItem("pdf_merge", "PDF Merger", "Combine multiple PDFs into one", Icons.Rounded.MergeType, "PDF"),
        StudioToolItem("pdf_split", "PDF Splitter", "Extract a specific page range", Icons.Rounded.CallSplit, "PDF"),
        StudioToolItem("img_convert", "Image Converter", "Convert JPG, PNG, WEBP, PDF", Icons.Rounded.Transform, "Photos"),
        StudioToolItem("vid_convert", "Video Converter", "MP4, MKV, MOV, MPEG, WEBM", Icons.Rounded.VideoSettings, "Video"),
        StudioToolItem("vid_trim", "Video Trimmer", "Cut start/end range locally", Icons.Rounded.ContentCut, "Video"),
        StudioToolItem("file_rename", "File Renamer", "Batch rename with prefix/suffix", Icons.Rounded.DriveFileRenameOutline, "Files"),
        StudioToolItem("zip_extract", "ZIP Extractor", "Extract or bundle .zip archives", Icons.Rounded.FolderZip, "Archive"),
        StudioToolItem("text_format", "Text Formatter", "Case, trim, sort, pretty JSON", Icons.Rounded.TextFormat, "Text"),
        StudioToolItem("qr_gen", "QR Generator", "Create scannable offline QR codes", Icons.Rounded.QrCode2, "Utility"),
        StudioToolItem("color_picker", "Color Picker", "Inspect HEX, RGB & studio palettes", Icons.Rounded.Palette, "Design"),
        StudioToolItem("word_count", "Word Counter", "Words, lines & reading time", Icons.Rounded.Analytics, "Text"),
        StudioToolItem("file_info", "File Information", "MIME, size & SHA-256 checksum", Icons.Rounded.Info, "Inspect"),
        StudioToolItem("dupe_finder", "Duplicate Finder", "Detect identical files by hash", Icons.Rounded.FileCopy, "Cleanup"),
        StudioToolItem("batch_tools", "Batch Tools", "Bundle or convert multiple files", Icons.Rounded.DynamicFeed, "Batch")
    )
}
