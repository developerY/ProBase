use crate::models::{Crossword, CrosswordClue, SourceContent, MAX_CLOUDFLARE_ASSET_BYTES};
use anyhow::{bail, Result};
use chrono::{DateTime, NaiveDate};
use std::collections::HashSet;
use std::fs;
use std::path::Path;

const VALID_CONTAINER_TONES: &[&str] = &[
    "SURFACE_VARIANT_PRIMARY",
    "SECONDARY_CONTAINER",
    "SURFACE_CONTAINER_PRIMARY",
    "SURFACE_CONTAINER_SECONDARY",
];

pub fn validate_source_content(content: &SourceContent, assets_dir: &Path) -> Result<()> {
    if content.metadata.bundle_version == 0 {
        bail!("metadata.bundleVersion must be >= 1");
    }
    DateTime::parse_from_rfc3339(&content.metadata.generated_at).map_err(|e| {
        anyhow::anyhow!(
            "metadata.generatedAt '{}' is not valid RFC3339: {e}",
            content.metadata.generated_at
        )
    })?;
    if content.metadata.all_interests.is_empty() {
        bail!("metadata.allInterests must not be empty");
    }

    if content.subjects.is_empty() {
        bail!("subjects.json must contain at least one subject");
    }
    if content.paths.is_empty() {
        bail!("paths.json must contain at least one learning path");
    }
    if content.lessons.is_empty() {
        bail!("lessons.json must contain at least one lesson");
    }
    if content.daily_words.is_empty() {
        bail!("word_of_the_day.json must contain at least one daily word");
    }
    if content.crosswords.is_empty() {
        bail!("crosswords.json must contain at least one crossword");
    }

    // Enforce both per-collection AND global ID uniqueness across all content collections.
    let mut seen_any_id: HashSet<&str> = HashSet::new();

    let mut subject_ids = HashSet::new();
    for subject in &content.subjects {
        ensure_non_empty(&subject.id, "subject.id")?;
        ensure_non_empty(&subject.title, &format!("subject '{}'.title", subject.id))?;
        ensure_non_empty(
            &subject.subtitle,
            &format!("subject '{}'.subtitle", subject.id),
        )?;
        ensure_non_empty(
            &subject.icon_type,
            &format!("subject '{}'.iconType", subject.id),
        )?;
        if !VALID_CONTAINER_TONES.contains(&subject.container_tone.as_str()) {
            bail!(
                "Subject '{}' has unsupported containerTone '{}'",
                subject.id,
                subject.container_tone
            );
        }
        if !subject_ids.insert(subject.id.as_str()) || !seen_any_id.insert(subject.id.as_str()) {
            bail!("Duplicate ID '{}' in subjects", subject.id);
        }
    }

    let mut lesson_ids = HashSet::new();
    for lesson in &content.lessons {
        ensure_non_empty(&lesson.id, "lesson.id")?;
        if !lesson_ids.insert(lesson.id.as_str()) {
            bail!("Duplicate lesson ID '{}'", lesson.id);
        }
        if !seen_any_id.insert(lesson.id.as_str()) {
            bail!(
                "Duplicate ID '{}' collides across content collections (lesson)",
                lesson.id
            );
        }
        if !subject_ids.contains(lesson.subject_id.as_str()) {
            bail!(
                "Lesson '{}' references unknown subjectId '{}'",
                lesson.id,
                lesson.subject_id
            );
        }
        ensure_non_empty(&lesson.title, &format!("lesson '{}'.title", lesson.id))?;
        ensure_non_empty(&lesson.hook, &format!("lesson '{}'.hook", lesson.id))?;
        ensure_non_empty(
            &lesson.category_label,
            &format!("lesson '{}'.categoryLabel", lesson.id),
        )?;
        ensure_non_empty(
            &lesson.image_content_description,
            &format!("lesson '{}'.imageContentDescription", lesson.id),
        )?;
        if lesson.read_minutes == 0 {
            bail!("Lesson '{}' must have readMinutes >= 1", lesson.id);
        }
        validate_asset_file(
            assets_dir,
            &lesson.image_asset,
            &format!("lesson '{}'", lesson.id),
        )?;

        if lesson.points.is_empty() {
            bail!("Lesson '{}' must contain at least one point", lesson.id);
        }
        let mut point_numbers = HashSet::new();
        for pt in &lesson.points {
            if pt.number == 0 || !point_numbers.insert(pt.number) {
                bail!(
                    "Lesson '{}' has invalid or duplicate point number {}",
                    lesson.id,
                    pt.number
                );
            }
            ensure_non_empty(&pt.title, &format!("lesson '{}' point.title", lesson.id))?;
            ensure_non_empty(&pt.body, &format!("lesson '{}' point.body", lesson.id))?;
        }

        ensure_non_empty(
            &lesson.knowledge_check.question,
            &format!("lesson '{}' knowledgeCheck.question", lesson.id),
        )?;
        ensure_non_empty(
            &lesson.knowledge_check.explanation,
            &format!("lesson '{}' knowledgeCheck.explanation", lesson.id),
        )?;
        if lesson.knowledge_check.choices.len() < 2 {
            bail!(
                "Lesson '{}' knowledgeCheck must have at least 2 choices",
                lesson.id
            );
        }
        if !lesson.knowledge_check.choices.iter().any(|c| c.is_correct) {
            bail!(
                "Lesson '{}' knowledgeCheck must have at least one correct choice",
                lesson.id
            );
        }
        for choice in &lesson.knowledge_check.choices {
            ensure_non_empty(
                &choice.label,
                &format!("lesson '{}' knowledgeCheck.choice.label", lesson.id),
            )?;
        }
    }

    if !lesson_ids.contains(content.metadata.daily_discovery_lesson_id.as_str()) {
        bail!(
            "metadata.dailyDiscoveryLessonId '{}' does not match any lesson",
            content.metadata.daily_discovery_lesson_id
        );
    }
    for subject in &content.subjects {
        if !lesson_ids.contains(subject.default_lesson_id.as_str()) {
            bail!(
                "Subject '{}' references unknown defaultLessonId '{}'",
                subject.id,
                subject.default_lesson_id
            );
        }
    }

    let mut path_ids = HashSet::new();
    for path in &content.paths {
        ensure_non_empty(&path.id, "path.id")?;
        if !path_ids.insert(path.id.as_str()) {
            bail!("Duplicate path ID '{}'", path.id);
        }
        if !seen_any_id.insert(path.id.as_str()) {
            bail!(
                "Duplicate ID '{}' collides across content collections (path)",
                path.id
            );
        }
        ensure_non_empty(&path.title, &format!("path '{}'.title", path.id))?;
        ensure_non_empty(&path.subtitle, &format!("path '{}'.subtitle", path.id))?;
        if path.lesson_ids.is_empty() {
            bail!("Path '{}' must contain at least one lessonId", path.id);
        }
        if path.total_lessons != path.lesson_ids.len() {
            bail!(
                "Path '{}' totalLessons ({}) does not match lessonIds count ({})",
                path.id,
                path.total_lessons,
                path.lesson_ids.len()
            );
        }
        if path.lesson_titles.len() != path.lesson_ids.len() {
            bail!(
                "Path '{}' lessonTitles count ({}) does not match lessonIds count ({})",
                path.id,
                path.lesson_titles.len(),
                path.lesson_ids.len()
            );
        }
        for lid in &path.lesson_ids {
            if !lesson_ids.contains(lid.as_str()) {
                bail!("Path '{}' references unknown lessonId '{}'", path.id, lid);
            }
        }
        validate_asset_file(
            assets_dir,
            &path.image_asset,
            &format!("path '{}'", path.id),
        )?;
    }

    let mut word_ids = HashSet::new();
    for word in &content.daily_words {
        ensure_non_empty(&word.id, "dailyWord.id")?;
        if !word_ids.insert(word.id.as_str()) {
            bail!("Duplicate daily word ID '{}'", word.id);
        }
        if !seen_any_id.insert(word.id.as_str()) {
            bail!(
                "Duplicate ID '{}' collides across content collections (dailyWord)",
                word.id
            );
        }
        validate_iso_date(&word.publish_date, &format!("dailyWord '{}'", word.id))?;
        ensure_non_empty(&word.word, &format!("dailyWord '{}'.word", word.id))?;
        ensure_non_empty(
            &word.pronunciation,
            &format!("dailyWord '{}'.pronunciation", word.id),
        )?;
        ensure_non_empty(
            &word.part_of_speech,
            &format!("dailyWord '{}'.partOfSpeech", word.id),
        )?;
        ensure_non_empty(
            &word.definition,
            &format!("dailyWord '{}'.definition", word.id),
        )?;
        ensure_non_empty(
            &word.example_sentence,
            &format!("dailyWord '{}'.exampleSentence", word.id),
        )?;
        ensure_non_empty(&word.origin, &format!("dailyWord '{}'.origin", word.id))?;
    }

    let mut crossword_ids = HashSet::new();
    for cw in &content.crosswords {
        ensure_non_empty(&cw.id, "crossword.id")?;
        if !crossword_ids.insert(cw.id.as_str()) {
            bail!("Duplicate crossword ID '{}'", cw.id);
        }
        if !seen_any_id.insert(cw.id.as_str()) {
            bail!(
                "Duplicate ID '{}' collides across content collections (crossword)",
                cw.id
            );
        }
        validate_crossword(cw)?;
    }

    Ok(())
}

fn ensure_non_empty(val: &str, field_name: &str) -> Result<()> {
    if val.trim().is_empty() {
        bail!("Field '{field_name}' must not be empty");
    }
    Ok(())
}

fn validate_iso_date(date_str: &str, owner: &str) -> Result<()> {
    NaiveDate::parse_from_str(date_str, "%Y-%m-%d")
        .map_err(|e| anyhow::anyhow!("{owner} has invalid publishDate '{date_str}': {e}"))?;
    Ok(())
}

fn validate_asset_file(assets_dir: &Path, filename: &str, owner: &str) -> Result<()> {
    if filename.trim().is_empty() {
        bail!("{owner} has empty imageAsset");
    }
    if filename.contains('/') || filename.contains('\\') || filename.contains("..") {
        bail!("{owner} imageAsset '{filename}' must be a plain filename without path separators");
    }
    if !filename.ends_with(".webp") {
        bail!("{owner} imageAsset '{filename}' must be an optimized .webp file");
    }
    let full_path = assets_dir.join(filename);
    let metadata = fs::metadata(&full_path).map_err(|_| {
        anyhow::anyhow!(
            "{owner} references missing asset '{}' (expected at '{}')",
            filename,
            full_path.display()
        )
    })?;
    if !metadata.is_file() {
        bail!(
            "{owner} asset '{}' is not a regular file",
            full_path.display()
        );
    }
    if metadata.len() == 0 {
        bail!("{owner} asset '{}' is empty (0 bytes)", full_path.display());
    }
    if metadata.len() > MAX_CLOUDFLARE_ASSET_BYTES {
        bail!(
            "{owner} asset '{}' ({} bytes) exceeds 20 MiB Cloudflare safety cap",
            filename,
            metadata.len()
        );
    }
    Ok(())
}

pub fn validate_crossword(cw: &Crossword) -> Result<()> {
    ensure_non_empty(&cw.title, &format!("crossword '{}'.title", cw.id))?;
    ensure_non_empty(&cw.difficulty, &format!("crossword '{}'.difficulty", cw.id))?;
    validate_iso_date(&cw.publish_date, &format!("crossword '{}'", cw.id))?;

    if cw.width < 3 || cw.height < 3 || cw.width > 25 || cw.height > 25 {
        bail!(
            "Crossword '{}' dimensions {}x{} out of allowed range (3..=25)",
            cw.id,
            cw.width,
            cw.height
        );
    }
    if cw.solution_grid.len() != cw.height {
        bail!(
            "Crossword '{}' solutionGrid row count ({}) != height ({})",
            cw.id,
            cw.solution_grid.len(),
            cw.height
        );
    }

    let mut grid: Vec<Vec<char>> = Vec::with_capacity(cw.height);
    let mut has_letter = false;
    for (r, row_str) in cw.solution_grid.iter().enumerate() {
        let chars: Vec<char> = row_str.chars().collect();
        if chars.len() != cw.width {
            bail!(
                "Crossword '{}' row {} length ({}) != width ({})",
                cw.id,
                r,
                chars.len(),
                cw.width
            );
        }
        for (c, &ch) in chars.iter().enumerate() {
            if ch != '.' && !ch.is_ascii_uppercase() {
                bail!(
                    "Crossword '{}' cell ({}, {}) contains invalid character '{}' (must be '.' or 'A'-'Z')",
                    cw.id,
                    r,
                    c,
                    ch
                );
            }
            if ch.is_ascii_uppercase() {
                has_letter = true;
            }
        }
        grid.push(chars);
    }
    if !has_letter {
        bail!("Crossword '{}' solutionGrid contains no letters", cw.id);
    }

    if cw.clues.across.is_empty() {
        bail!("Crossword '{}' must have at least one across clue", cw.id);
    }
    if cw.clues.down.is_empty() {
        bail!("Crossword '{}' must have at least one down clue", cw.id);
    }

    validate_clue_list(&cw.id, &grid, cw.width, cw.height, &cw.clues.across, true)?;
    validate_clue_list(&cw.id, &grid, cw.width, cw.height, &cw.clues.down, false)?;

    Ok(())
}

fn validate_clue_list(
    cw_id: &str,
    grid: &[Vec<char>],
    width: usize,
    height: usize,
    clues: &[CrosswordClue],
    is_across: bool,
) -> Result<()> {
    let dir_name = if is_across { "across" } else { "down" };
    let mut numbers = HashSet::new();

    for clue in clues {
        if clue.number == 0 || !numbers.insert(clue.number) {
            bail!(
                "Crossword '{}' has invalid or duplicate {} clue number {}",
                cw_id,
                dir_name,
                clue.number
            );
        }
        ensure_non_empty(
            &clue.clue,
            &format!("crossword '{}' {} clue #{}", cw_id, dir_name, clue.number),
        )?;
        if clue.length < 2 {
            bail!(
                "Crossword '{}' {} clue #{} must have length >= 2 (got {})",
                cw_id,
                dir_name,
                clue.number,
                clue.length
            );
        }

        if is_across {
            if clue.row >= height || clue.col >= width || clue.col + clue.length > width {
                bail!(
                    "Crossword '{}' across clue #{} at ({}, {}) len {} exceeds {}x{} bounds",
                    cw_id,
                    clue.number,
                    clue.row,
                    clue.col,
                    clue.length,
                    width,
                    height
                );
            }
            if clue.col > 0 && grid[clue.row][clue.col - 1] != '.' {
                bail!(
                    "Crossword '{}' across clue #{} at ({}, {}) does not start at grid edge or after '.'",
                    cw_id,
                    clue.number,
                    clue.row,
                    clue.col
                );
            }
            if clue.col + clue.length < width && grid[clue.row][clue.col + clue.length] != '.' {
                bail!(
                    "Crossword '{}' across clue #{} at ({}, {}) len {} stops before end of word",
                    cw_id,
                    clue.number,
                    clue.row,
                    clue.col,
                    clue.length
                );
            }
            for offset in 0..clue.length {
                let ch = grid[clue.row][clue.col + offset];
                if !ch.is_ascii_uppercase() {
                    bail!(
                        "Crossword '{}' across clue #{} crosses black/non-letter cell '{}' at ({}, {})",
                        cw_id,
                        clue.number,
                        ch,
                        clue.row,
                        clue.col + offset
                    );
                }
            }
        } else {
            if clue.col >= width || clue.row >= height || clue.row + clue.length > height {
                bail!(
                    "Crossword '{}' down clue #{} at ({}, {}) len {} exceeds {}x{} bounds",
                    cw_id,
                    clue.number,
                    clue.row,
                    clue.col,
                    clue.length,
                    width,
                    height
                );
            }
            if clue.row > 0 && grid[clue.row - 1][clue.col] != '.' {
                bail!(
                    "Crossword '{}' down clue #{} at ({}, {}) does not start at grid edge or after '.'",
                    cw_id,
                    clue.number,
                    clue.row,
                    clue.col
                );
            }
            if clue.row + clue.length < height && grid[clue.row + clue.length][clue.col] != '.' {
                bail!(
                    "Crossword '{}' down clue #{} at ({}, {}) len {} stops before end of word",
                    cw_id,
                    clue.number,
                    clue.row,
                    clue.col,
                    clue.length
                );
            }
            for offset in 0..clue.length {
                let ch = grid[clue.row + offset][clue.col];
                if !ch.is_ascii_uppercase() {
                    bail!(
                        "Crossword '{}' down clue #{} crosses black/non-letter cell '{}' at ({}, {})",
                        cw_id,
                        clue.number,
                        ch,
                        clue.row + offset,
                        clue.col
                    );
                }
            }
        }
    }

    Ok(())
}
