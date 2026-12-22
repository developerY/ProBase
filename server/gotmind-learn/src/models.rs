use serde::{Deserialize, Serialize};

pub const MAX_CLOUDFLARE_ASSET_BYTES: u64 = 20 * 1024 * 1024; // 20 MiB safety cap (< 25 MiB CF Pages limit)
pub const DEFAULT_KEY_ID: &str = "gotmind-learn-prod-01";
pub const ZSTD_COMPRESSION_LEVEL: i32 = 19;

#[derive(Debug, Clone, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub struct SourceMetadata {
    pub bundle_version: u32,
    pub generated_at: String,
    pub daily_discovery_lesson_id: String,
    pub all_interests: Vec<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub struct SourceSubject {
    pub id: String,
    pub sort_order: u32,
    pub title: String,
    pub subtitle: String,
    pub icon_type: String,
    pub container_tone: String,
    pub default_lesson_id: String,
}

#[derive(Debug, Clone, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub struct SourcePath {
    pub id: String,
    pub sort_order: u32,
    pub title: String,
    pub subtitle: String,
    pub total_lessons: usize,
    pub lesson_titles: Vec<String>,
    pub lesson_ids: Vec<String>,
    pub image_asset: String,
    pub is_featured: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub struct LessonPoint {
    pub number: u32,
    pub title: String,
    pub body: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub struct QuizChoice {
    pub label: String,
    pub is_correct: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub struct KnowledgeCheck {
    pub question: String,
    pub choices: Vec<QuizChoice>,
    pub explanation: String,
}

#[derive(Debug, Clone, Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub struct SourceLesson {
    pub id: String,
    pub sort_order: u32,
    pub subject_id: String,
    pub category_label: String,
    pub title: String,
    pub hook: String,
    pub read_minutes: u32,
    pub image_asset: String,
    pub image_content_description: String,
    pub points: Vec<LessonPoint>,
    pub knowledge_check: KnowledgeCheck,
    pub zen_connection_title: String,
    pub zen_soundscape_id: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub struct DailyWord {
    pub id: String,
    pub publish_date: String,
    pub word: String,
    pub pronunciation: String,
    pub part_of_speech: String,
    pub definition: String,
    pub example_sentence: String,
    pub origin: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub struct CrosswordClue {
    pub number: u32,
    pub row: usize,
    pub col: usize,
    pub length: usize,
    pub clue: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub struct CrosswordClues {
    pub across: Vec<CrosswordClue>,
    pub down: Vec<CrosswordClue>,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub struct Crossword {
    pub id: String,
    pub title: String,
    pub difficulty: String,
    pub publish_date: String,
    pub width: usize,
    pub height: usize,
    pub solution_grid: Vec<String>,
    pub clues: CrosswordClues,
}

#[derive(Debug, Clone)]
pub struct SourceContent {
    pub metadata: SourceMetadata,
    pub subjects: Vec<SourceSubject>,
    pub paths: Vec<SourcePath>,
    pub lessons: Vec<SourceLesson>,
    pub daily_words: Vec<DailyWord>,
    pub crosswords: Vec<Crossword>,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct CanonicalPath {
    pub id: String,
    pub sort_order: u32,
    pub title: String,
    pub subtitle: String,
    pub total_lessons: usize,
    pub lesson_titles: Vec<String>,
    pub lesson_ids: Vec<String>,
    pub image_path: String,
    pub is_featured: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct CanonicalLesson {
    pub id: String,
    pub sort_order: u32,
    pub subject_id: String,
    pub category_label: String,
    pub title: String,
    pub hook: String,
    pub read_minutes: u32,
    pub image_path: String,
    pub image_content_description: String,
    pub points: Vec<LessonPoint>,
    pub knowledge_check: KnowledgeCheck,
    pub zen_connection_title: String,
    pub zen_soundscape_id: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct CanonicalBundle {
    pub schema_version: u32,
    pub bundle_version: u32,
    pub generated_at: String,
    pub daily_discovery_lesson_id: String,
    pub all_interests: Vec<String>,
    pub subjects: Vec<SourceSubject>,
    pub paths: Vec<CanonicalPath>,
    pub lessons: Vec<CanonicalLesson>,
    pub daily_words: Vec<DailyWord>,
    pub crosswords: Vec<Crossword>,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct BundleManifest {
    pub schema_version: u32,
    pub bundle_version: u32,
    pub key_id: String,
    pub bundle_path: String,
    pub sha256: String,
    pub signature: String,
    pub uncompressed_bytes: u64,
    pub compressed_bytes: u64,
    pub generated_at: String,
}
