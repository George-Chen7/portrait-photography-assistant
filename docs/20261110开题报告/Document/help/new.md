Your existing **Portrait Photography Pose Guidance** search covers recommendation and reference retrieval, but not the technical comparison you’re asking about. The literature splits into three separate problems: estimating landmarks on a phone, scoring the difference from a reference, and delivering feedback with low end-to-end latency. Few papers evaluate all three together.

### Mobile pose estimation

| Paper | What it establishes | Important limit |
|---|---|---|
| **BlazePose** [Baz20] — arXiv, 2020 | A 33-landmark, single-person model designed for mobile. On a Pixel 2 CPU, the paper reports 31 FPS for Lite and 10 FPS for Full, alongside PCK landmark accuracy. | This is landmark-estimation accuracy, not accuracy of matching a user to a target pose. The detector assumes the person’s head is visible. |
| **RTMPose** [Jia23b] — arXiv, 2023 | Provides useful separated timing figures: RTMPose-s takes 13.89 ms FP16 for pose-model inference on Snapdragon 865; detector-plus-pose takes 21.68 ms. | The timing is inference, not camera-to-feedback latency. The paper reports COCO AP, not reference-pose similarity. |
| **MobiPose** [Zha20] — SenSys, 2020; **MVPose** [Zha23] — IEEE TMC, 2023 | Mobile-system work on tracking people across video frames and reducing inference cost. Their abstracts report over 20 FPS with three people and over 30 FPS with four people, respectively. | These are multi-person estimation systems, not target-pose comparison studies. Full texts would help verify hardware and timing details. |
| **BlazePose GHUM Holistic** [Gri22] — arXiv, 2022 | Extends the representation to root-centered 3D body landmarks and reports device-specific inference timings. Potentially useful where a 2D view makes joint geometry ambiguous. | Its evaluations concern pose estimation, not matching against a user-selected pose. |

### Pose representation and reference comparison

| Paper | Why it matters | Important limit |
|---|---|---|
| **Learning a 3D Human Pose Distance Metric from Geometric Pose Descriptor** [Che11] — IEEE TVCG, 2011 | Foundational work on learning pose similarity from geometric relations among body parts, rather than relying only on raw joint-coordinate distance. | 3D motion-data work, not a mobile or live-camera system. |
| **Normalized Human Pose Features for Human Action Video Alignment** [Liu21b] — ICCV, 2021 | Maps poses to a canonical 3D skeleton to reduce differences from body proportions and global orientation, then learns a pose embedding for alignment and retrieval. | A useful invariance method, but not demonstrated as on-device, live reference feedback. |
| **PoseCoach** [Liu22] — IEEE TVCG | Compares a novice’s running video with a chosen reference using 3D reconstructed poses, normalized bone lengths and orientation, and customizable joint-angle and relative-position features. Its user study evaluates how people interpret feedback. | It is a video-processing workflow, not a live phone app; the authors report the underlying pose reconstruction at about 1 FPS on CPU. The study tests feedback usability, not a ground-truth pose-similarity score. |
| **Real-time Pilates Posture Recognition System** [Kim23] — Springer conference volume, 2023 | A smartphone application using BlazePose landmarks and confidence-weighted joint-angle differences to produce a similarity score against reference movements. | The score is not independently validated against expert ratings, and the paper reports no app latency or FPS. Its abstract and results section also give different overall F1 values. |

**Recent scoring approaches.** A 2026 paper proposes cosine similarity over joint-angle vectors and reports 91 FPS, but its test uses ten video clips sampled at 100 frames each and reports speed on an M2 MacBook Air—not a smartphone. Treat it as an early scoring study, not evidence of mobile end-to-end performance. [Jun26]  A short 2026 IEEE conference paper proposes global normalization and a hybrid structural-similarity score for **frontal-view** yoga poses; the available abstract does not provide enough detail to assess its validation or runtime. [Che26b]

**Bibliographic note.** PoseCoach’s 2022 date reflects its early publication record; the final IEEE TVCG issue is volume 30, number 7, July 2024, pages 3180–3195. 

### Papers useful for evaluation design

- **Exercise quantification from single camera view markerless 3D pose estimation** [Mer24] compares derived joint-angle measurements with VICON data. Many reported exercise metrics have RMSE below 10°, but this validates biomechanical measurements—not similarity to a target pose.
- **Uncovering the Blind Spots of OKS-mAP** [Fan26] is an October 2026 arXiv preprint proposing visibility-stratified keypoint accuracy, joint-angle error, and temporal-jitter measures. Its experiments show why aggregate pose-estimation AP alone can hide errors on occluded joints. It does not benchmark mobile devices.

### Practical takeaways

- **Keep the accuracy claims separate.** COCO AP and PCK measure landmark estimation; neither tells you whether a pose-comparison score agrees with human judgment. Validate the score against expert ratings or controlled pose deviations.
- **Normalize deliberately.** Pelvis-centered coordinates and torso-scale normalization help with translation and body size. Joint angles avoid some scale dependence. Neither alone removes viewpoint effects in 2D; use view-matched references or test a 3D approach.
- **Treat confidence as part of the score.** BlazePose provides landmark visibility, and the Pilates system uses confidence weights. A comparison should down-weight or omit uncertain joints and report when too few reliable landmarks remain.
- **Measure interaction latency end to end.** Report camera-frame-to-feedback latency—ideally median and tail latency—on named phones. Model FPS or inference time does not include capture, rendering, and feedback updates.

The strongest starting set is **BlazePose, RTMPose, MobiPose/MVPose, PoseCoach, normalized pose features, and the 2026 angle-similarity paper**. I’ve also suggested PDFs for MobiPose, MVPose, and the ICCV normalization paper so their hardware and method details can be checked beyond the abstracts. A dedicated deep search could now focus on mobile deployment, pose-score validation, normalization, occlusion, and end-to-end latency.

---

## References

[Baz20] Bazarevsky, V., I. Grishchenko, K. Raveendran, T. L. Zhu, F. Zhang, and M. Grundmann. 2020. "BlazePose: On-device Real-time Body Pose tracking." ArXiv. https://doi.org/10.48550/arXiv.2006.10204

[Jia23b] Jiang, T., P. Lu, L. Zhang, N. Ma, R. Han, C. Lyu, Y. Li, and K. Chen. 2023. "RTMPose: Real-Time Multi-Person Pose Estimation based on MMPose." ArXiv. https://doi.org/10.48550/arXiv.2303.07399

[Zha20] Zhang, J., D. Zhang, X. Xu, F. Jia, Y. Liu, X. Liu, J. Ren, and Y. Zhang. 2020. "MobiPose: real-time multi-person pose estimation on mobile devices." Proceedings of the 18th Conference on Embedded Networked Sensor Systems. https://doi.org/10.1145/3384419.3430726

[Zha23] Zhang, J., D. Zhang, H. Yang, Y. Liu, J. Ren, X. Xu, F. Jia, and Y. Zhang. 2023. "MVPose: Realtime Multi-Person Pose Estimation Using Motion Vector on Mobile Devices." IEEE Transactions on Mobile Computing. https://doi.org/10.1109/TMC.2021.3139940

[Gri22] Grishchenko, I., V. Bazarevsky, A. Zanfir, E. G. Bazavan, M. Zanfir, R. Yee, K. Raveendran, M. Zhdanovich, M. Grundmann, and C. Sminchisescu. 2022. "BlazePose GHUM Holistic: Real-time 3D Human Landmarks and Pose Estimation." ArXiv. https://doi.org/10.48550/arXiv.2206.11678

[Che11] Chen, C., Y. Zhuang, F. Nie, Y. Yang, F. Wu, and J. Xiao. 2011. "Learning a 3D Human Pose Distance Metric from Geometric Pose Descriptor." IEEE Transactions on Visualization and Computer Graphics. https://doi.org/10.1109/TVCG.2010.272

[Liu21b] Liu, J., M. Shi, Q. Chen, H. Fu, and C. Tai. 2021. "Normalized Human Pose Features for Human Action Video Alignment." 2021 IEEE/CVF International Conference on Computer Vision (ICCV). https://doi.org/10.1109/ICCV48922.2021.01132

[Liu22] Liu, J., N. Saquib, Z. Chen, R. H. Kazi, L. Wei, H. Fu, and C. Tai. 2022. "PoseCoach: A Customizable Analysis and Visualization System for Video-Based Running Coaching." IEEE Transactions on Visualization and Computer Graphics. https://doi.org/10.1109/TVCG.2022.3230855

[Kim23] Kim, H., K. Oh, J. Kim, O. Kwon, J. Kwon, J. Choi, and S. Yoo. 2023. "Real-time Pilates Posture Recognition System Using Deep Learning Model." https://doi.org/10.1007/978-3-031-43950-6_1

[Jun26] Jung, S., J. Kang, and H. Seo. 2026. "A Human Pose Similarity Evaluation using Joint Angles." The Journal of Korean Institute of Information Technology. https://doi.org/10.14801/jkiit.2026.24.2.189

[Che26b] Chen, C., T. Hung, Y. Huang, I. T. Anggraini, Y. Xiao, N. Funabiki, and C. Fan. 2026. "Two-Dimensional Frontal Yoga Pose Assessment Method Based on Hybrid Structural Similarity." 2026 IEEE 2nd International Conference on Consumer Technology (ICCT-Pacific). https://doi.org/10.1109/ICCT-Pacific69083.2026.11518590

[Mer24] Mercadal-Baudart, C., C. Liu, G. Farrell, M. Boyne, J. G. Escribano, A. Smolic, and C. Simms. 2024. "Exercise quantification from single camera view markerless 3D pose estimation." Heliyon. https://doi.org/10.1016/j.heliyon.2024.e27596

[Fan26] Fan, Y. 2026. "Uncovering the Blind Spots of OKS-mAP: A Unified Protocol for Occlusion, Joint-Angle, and Temporal Evaluation of 2D Pose Estimators." https://arxiv.org/abs/2611.12911