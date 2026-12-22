pub mod compiler;
pub mod crypto;
pub mod models;
pub mod validator;

#[cfg(test)]
mod tests {
    use crate::compiler::{
        build_static_cdn_output, load_source_content, verify_static_cdn_output, BuildOptions,
    };
    use crate::crypto::{decode_verifying_key, generate_keypair_to_path, load_signing_key};
    use crate::models::{CrosswordClue, DEFAULT_KEY_ID};
    use crate::validator::{validate_crossword, validate_source_content};
    use ed25519_dalek::SigningKey;
    use std::fs;
    use std::path::{Path, PathBuf};
    use std::sync::atomic::{AtomicU64, Ordering};

    struct TempDir {
        path: PathBuf,
    }

    impl TempDir {
        fn new() -> Result<Self, std::io::Error> {
            static COUNTER: AtomicU64 = AtomicU64::new(0);
            let n = COUNTER.fetch_add(1, Ordering::Relaxed);
            let path = std::env::temp_dir().join(format!(
                "gotmind_learn_test_{}_{}",
                std::process::id(),
                n
            ));
            if path.exists() {
                let _ = fs::remove_dir_all(&path);
            }
            fs::create_dir_all(&path)?;
            Ok(Self { path })
        }

        fn path(&self) -> &Path {
            &self.path
        }
    }

    impl Drop for TempDir {
        fn drop(&mut self) {
            let _ = fs::remove_dir_all(&self.path);
        }
    }

    fn repo_content_dir() -> PathBuf {
        PathBuf::from(env!("CARGO_MANIFEST_DIR")).join("content")
    }

    fn fixed_test_signing_key() -> SigningKey {
        SigningKey::from_bytes(&[0x42u8; 32])
    }

    #[test]
    fn real_content_validates_cleanly() {
        let content_dir = repo_content_dir();
        let source = load_source_content(&content_dir).expect("source content should load");
        validate_source_content(&source, &content_dir.join("assets"))
            .expect("real GotMind Learn content must pass strict validation");
        assert_eq!(source.subjects.len(), 9);
        assert_eq!(source.paths.len(), 5);
        assert_eq!(source.lessons.len(), 11);
        assert!(source.daily_words.len() >= 4);
        assert!(source.crosswords.len() >= 3);
    }

    #[test]
    fn validator_rejects_duplicate_ids() {
        let content_dir = repo_content_dir();
        let mut source = load_source_content(&content_dir).unwrap();
        let mut dup = source.lessons[0].clone();
        dup.id = source.subjects[0].id.clone(); // cross-collection collision
        source.lessons.push(dup);

        let err = validate_source_content(&source, &content_dir.join("assets"))
            .expect_err("duplicate ID must be rejected");
        assert!(
            err.to_string().contains("Duplicate ID"),
            "unexpected error: {err}"
        );
    }

    #[test]
    fn validator_rejects_missing_image_reference() {
        let content_dir = repo_content_dir();
        let mut source = load_source_content(&content_dir).unwrap();
        source.lessons[0].image_asset = "img_learn_nonexistent.webp".to_string();

        let err = validate_source_content(&source, &content_dir.join("assets"))
            .expect_err("missing image asset must be rejected");
        assert!(
            err.to_string().contains("missing asset"),
            "unexpected error: {err}"
        );
    }

    #[test]
    fn validator_rejects_dangling_subject_and_lesson_references() {
        let content_dir = repo_content_dir();
        let mut source = load_source_content(&content_dir).unwrap();
        source.paths[0].lesson_ids[0] = "unknown_lesson_xyz".to_string();

        let err = validate_source_content(&source, &content_dir.join("assets"))
            .expect_err("unknown lessonId in path must be rejected");
        assert!(
            err.to_string().contains("unknown lessonId"),
            "unexpected error: {err}"
        );
    }

    #[test]
    fn validator_rejects_malformed_crossword_grids_and_clues() {
        let content_dir = repo_content_dir();
        let source = load_source_content(&content_dir).unwrap();

        // Case 1: Grid row width mismatch
        let mut bad_dim = source.crosswords[0].clone();
        bad_dim.solution_grid[0] = "TOO_WIDE".to_string();
        assert!(validate_crossword(&bad_dim).is_err());

        // Case 2: Clue crosses a black cell '.'
        let mut crosses_black = source.crosswords[0].clone();
        crosses_black.clues.across.push(CrosswordClue {
            number: 99,
            row: 4,
            col: 0,
            length: 5, // cell (4, 4) in cw_cosmic_01 is '.'
            clue: "Crosses black square".to_string(),
        });
        let err = validate_crossword(&crosses_black)
            .expect_err("clue crossing '.' must fail validation");
        assert!(err.to_string().contains("black/non-letter"));

        // Case 3: Out-of-bounds clue
        let mut oob = source.crosswords[0].clone();
        oob.clues.down[0].length = 6;
        assert!(validate_crossword(&oob).is_err());
    }

    #[test]
    fn deterministic_builds_produce_byte_identical_zst_and_sha256() {
        let content_dir = repo_content_dir();
        let out_a = TempDir::new().unwrap();
        let out_b = TempDir::new().unwrap();
        let signing_key = fixed_test_signing_key();

        let res_a = build_static_cdn_output(&BuildOptions {
            input_dir: &content_dir,
            output_dir: out_a.path(),
            base_url: Some("https://cdn.gotmind.app"),
            key_id: DEFAULT_KEY_ID,
            bundle_version_override: None,
            generated_at_override: None,
            signing_key: &signing_key,
        })
        .unwrap();

        let res_b = build_static_cdn_output(&BuildOptions {
            input_dir: &content_dir,
            output_dir: out_b.path(),
            base_url: Some("https://cdn.gotmind.app"),
            key_id: DEFAULT_KEY_ID,
            bundle_version_override: None,
            generated_at_override: None,
            signing_key: &signing_key,
        })
        .unwrap();

        assert_eq!(res_a.canonical_json_bytes, res_b.canonical_json_bytes);
        assert_eq!(res_a.compressed_zst_bytes, res_b.compressed_zst_bytes);
        assert_eq!(res_a.manifest.sha256, res_b.manifest.sha256);
        assert_eq!(res_a.manifest.signature, res_b.manifest.signature);
        assert_eq!(res_a.manifest, res_b.manifest);

        // Verify JSON object keys are camelCase as specified
        let manifest_str = fs::read_to_string(&res_a.manifest_path).unwrap();
        assert!(manifest_str.contains("\"bundleVersion\": 1"));
        assert!(manifest_str.contains("\"keyId\": \"gotmind-learn-prod-01\""));
        assert!(manifest_str.contains("\"uncompressedBytes\":"));
    }

    #[test]
    fn cryptographic_round_trip_keygen_build_verify_and_tamper_detection() {
        let content_dir = repo_content_dir();
        let tmp = TempDir::new().unwrap();
        let key_path = tmp.path().join("keys").join("dev-ed25519.key");
        let public_dir = tmp.path().join("public");

        let kp_info = generate_keypair_to_path(&key_path, false).unwrap();
        let signing_key = load_signing_key(None, Some(&key_path)).unwrap();
        let verifying_key = decode_verifying_key(&kp_info.public_key_b64).unwrap();

        let built = build_static_cdn_output(&BuildOptions {
            input_dir: &content_dir,
            output_dir: &public_dir,
            base_url: None,
            key_id: DEFAULT_KEY_ID,
            bundle_version_override: None,
            generated_at_override: None,
            signing_key: &signing_key,
        })
        .unwrap();

        let (verified_manifest, verified_bundle) =
            verify_static_cdn_output(&public_dir, &verifying_key, Some(DEFAULT_KEY_ID))
                .expect("untampered output must pass SHA-256 + Ed25519 + zstd verification");
        assert_eq!(verified_manifest, built.manifest);
        assert_eq!(verified_bundle.lessons.len(), 11);
        assert!(public_dir.join("_headers").is_file());

        // Wrong public key MUST fail signature verification
        let wrong_key = SigningKey::from_bytes(&[0x99u8; 32]).verifying_key();
        let wrong_key_err =
            verify_static_cdn_output(&public_dir, &wrong_key, Some(DEFAULT_KEY_ID))
                .expect_err("wrong public key must fail verification");
        assert!(wrong_key_err
            .to_string()
            .contains("signature verification failed"));

        // Tampered .zst byte MUST fail SHA-256 check BEFORE decompression
        let mut raw_zst = fs::read(&built.bundle_zst_path).unwrap();
        let last_idx = raw_zst.len() - 1;
        raw_zst[last_idx] ^= 0x01;
        fs::write(&built.bundle_zst_path, &raw_zst).unwrap();

        let sha_err = verify_static_cdn_output(&public_dir, &verifying_key, Some(DEFAULT_KEY_ID))
            .expect_err("tampered .zst byte must fail SHA-256 check");
        assert!(sha_err.to_string().contains("SHA-256 integrity mismatch"));

        // Restore .zst bytes, tamper signature in manifest.json -> MUST fail Ed25519 verification
        raw_zst[last_idx] ^= 0x01;
        fs::write(&built.bundle_zst_path, &raw_zst).unwrap();

        let mut tampered_manifest = built.manifest.clone();
        tampered_manifest.signature =
            base64::Engine::encode(&base64::engine::general_purpose::STANDARD, [0u8; 64]);
        fs::write(
            &built.manifest_path,
            serde_json::to_string_pretty(&tampered_manifest).unwrap(),
        )
        .unwrap();

        let sig_err = verify_static_cdn_output(&public_dir, &verifying_key, Some(DEFAULT_KEY_ID))
            .expect_err("tampered signature must fail Ed25519 verification");
        assert!(sig_err
            .to_string()
            .contains("signature verification failed"));
    }
}
