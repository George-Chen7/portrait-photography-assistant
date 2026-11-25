# Portrait Photography Pose Guidance

##### [**Undermind**](https://undermind.ai)

---

**Research Goal:** Conduct a literature review for an undergraduate software engineering thesis on real-time intelligent portrait photography guidance using vision-language models and human pose estimation. Keep portrait photography as the primary focus, using InspireMePosing and ShutterMuse as starting points, and include adjacent work in fashion photography, virtual photography, and context-aware pose recommendation only when its methods are directly transferable to portrait photography. Exclude studies focused solely on human pose estimation or generic pose generation without meaningful relevance to photographic pose recommendation. Prioritize real-time and interactive systems, while retaining representative offline studies that establish important methods or demonstrate significant advances. Organize the literature by methodological development: traditional image retrieval and reference-pose matching; context-aware pose recommendation using deep learning; semantic scene understanding and personalized pose recommendation; and vision-language-model-based pose recommendation. For each relevant study, establish its research problem, inputs, core method, output representation (such as a reference photograph, skeletal keypoints, or actionable instructions), evaluation methods, demonstrated contributions and findings, and limitations. Distinguish experimental evidence from proposed or potential applications. Verify publication details, prioritizing peer-reviewed research while including relevant recent preprints where appropriate. Synthesize how photographic pose recommendation has evolved and assess which demonstrated methods could support a real-time Android-based portrait photography guidance system, without presuming that existing research is inadequate.

*Found 58 papers · November 24, 2026 · Estimated coverage of relevant papers: 98%*

## Summary of Results

Portrait guidance has evolved from matching scene composition to professional examples into live, scene-conditioned pose retrieval, while vision-language models (VLMs) are only beginning to unify subject pose with capture-time decisions \[15, 3, 8, 1, 2\].

#### Retrieval to context-aware guidance

Early methods encoded saliency and geometric composition to recommend a person’s position and pose \[15\], or retrieved compatible poses and synthesized their placement in a landscape \[4\]. InspireMePosing maps scene features to portrait examples and was evaluated in a camera app and user study \[3\]; PhotoHelper combines deep features, a modified random forest, and a composition-matching score to return reference photos and spatial guidance, with evaluations reporting improved aesthetic quality \[8\]. These systems chiefly output exemplars and placement cues, not detailed body instructions.

Context-aware systems add background semantics and live interaction: Where2Stand learns human–scenery placement and runs on Android \[27\]. InstaPose retrieves scene-matched poses with a ViT, diversifies results using DPP reranking, and translates keypoint differences into short instructions; it reports 85.4% top-1 retrieval accuracy and 2–3-second backend execution \[1\]. Its benchmark and runtime results do not establish continuous on-device latency or user benefit. Selfie systems demonstrate narrower personalization: Virtual Portraitist adapts head-angle advice to face appearance and initial pose \[18\].

#### VLMs and implementation implications

ShutterMuse (2026 arXiv preprint) trains an MLLM on 130K annotated samples for composition decisions and scene-conditioned pose recommendations; reported evidence is benchmark performance, not a demonstrated Android capture-time deployment \[2\]. A practical Android design can combine preview-time person keypoints, scene-conditioned reference retrieval, and concise joint-difference instructions—components already demonstrated separately. Evaluation should distinguish retrieval accuracy, instruction executability, aesthetic preference, latency, and user outcomes; evidence across these dimensions remains uneven.

## Paper Catalog (58 papers)

|  | Year | Cit/yr | Title | Authors | Journal |
|---:|:--:|:--:|:---|:---|:---|
| 1 | 2025 |  | InstaPose: Scene-Aware Pose Recommendation via Vision Transformers and Diversity-Optimized Reranking ([link](https://doi.org/10.1109/ICCVW69036.2025.00286)) | Yunkai Ji and I-Han Hsiao | 2025 IEEE/CVF International Conference on Computer Vision Workshops (ICCVW) |
| 2 | 2026 | 4.0 | ShutterMuse: Capture-Time Photography Guidance with MLLMs ([link](https://doi.org/10.48550/arXiv.2606.25763)) | Jiayu Li et al. | ArXiv |
| 3 | 2018 | 0.1 | InspireMePosing: Learn Pose and Composition from Portrait Examples ([link](https://doi.org/10.2312/PG.20181274)) | B. Sheng et al. | Pacific Conference on Computer Graphics and Applications |
| 4 | 2014 | 2.1 | Pose Maker: A Pose Recommendation System for Person in the Landscape Photographing ([link](https://doi.org/10.1145/2647868.2655053)) | Shuang Ma, Yang-Yu Fan, and Chang Wen Chen | Proceedings of the 22nd ACM international conference on Multimedia |
| 5 | 2013 | 1.1 | Data-driven suggestions for portrait posing ([link](https://doi.org/10.1145/2542355.2542391)) | H. Fu, Xiaoguang Han, and Quoc Huy Phan | SIGGRAPH Asia 2013 Technical Briefs |
| 6 | 2017 | 0.8 | Intelligent Portrait Composition Assistance: Integrating Deep-learned Models and Photography Idea Retrieval ([link](https://doi.org/10.1145/3126686.3126710)) | F. Farhat, Mohammad Mahdi Kamani, Sahil Mishra, and J. Z. Wang | Proceedings of the on Thematic Workshops of ACM Multimedia 2017 |
| 7 | 2025 |  | PAGD: Pose-Aesthetic Guided Dual-Stage Framework for Pose Recommendation and Beautification ([link](https://doi.org/10.1145/3746278.3759383)) | Xianglong Zeng, Xin Jin, Chen-Feng Du, and Duhe Wang | Proceedings of the 3rd International Workshop on Multimedia Content Generation and Evaluation: New Methods and Practice |
| 8 | 2023 | 42 | PhotoHelper: Portrait Photographing Guidance Via Deep Feature Retrieval and Fusion ([link](https://doi.org/10.1109/TMM.2022.3144890)) | Nan Jiang, B. Sheng, Ping Li, and Tong-Yee Lee | IEEE Transactions on Multimedia |
| 9 | 2026 | 2.0 | Before the Shutter: Aesthetic and Actionable Portrait Photography Planning in 3D Scenes ([link](https://doi.org/10.48550/arXiv.2605.30318)) | Ruixia Jiang and Chang-Wen Chen | ArXiv |
| 10 | 2018 | 0.5 | CAPTAIN: Comprehensive Composition Assistance for Photo Taking ([link](https://doi.org/10.1145/3462762)) | F. Farhat, Mohammad Mahdi Kamani, and J. Z. Wang | ACM Transactions on Multimedia Computing, Communications, and Applications (TOMM) |
| 11 | 2025 | 0.7 | Poster: InstaPose: Dynamic Photography Feedback via Adaptive Pose Recommendation System ([link](https://doi.org/10.1145/3711875.3734571)) | Yunkai Ji and I-Han Hsiao | Proceedings of the 23rd Annual International Conference on Mobile Systems, Applications and Services |
| 12 | 2023 | 1.0 | Human Pose Recommendation and Professionalization ([link](https://doi.org/10.1145/3607541.3616814)) | Xin Jin, Chen-Yu Fan, Biao Wang, Chao-En Xiao, and Chao Xia | Proceedings of the 1st International Workshop on Multimedia Content Generation and Evaluation: New Methods and Practice |
| 13 | 2017 | 1.7 | Discovering Triangles in Portraits for Supporting Photographic Creation ([link](https://doi.org/10.1109/TMM.2017.2740026)) | Siqiong He, Zi-Han Zhou, F. Farhat, and J. Z. Wang | IEEE Transactions on Multimedia |
| 14 | 2015 | 0.4 | Strategy for aesthetic photography recommendation via collaborative composition model ([link](https://doi.org/10.1049/iet-cvi.2014.0276)) | Yan-Hao Zhang et al. | IET Comput. Vis. |
| 15 | 2012 | 1.1 | Aesthetic composition represetation for portrait photographing recommendation ([link](https://doi.org/10.1109/ICIP.2012.6467469)) | Yan-Hao Zhang, Xiao-Shuai Sun, Hong-Xun Yao, Lei Qin, and Qingming Huang | 2012 19th IEEE International Conference on Image Processing |
| 16 | 2018 | 1.3 | Adaptive recommendation for photo pose via deep learning ([link](https://doi.org/10.1007/s11042-018-5705-2)) | Tong Hao, Qian Wang, Dan Wu, and Jin-Sheng Sun | Multimedia Tools and Applications |
| 17 | 2021 | 2.5 | Aesthetic Evaluation and Guidance for Mobile Photography ([link](https://doi.org/10.1145/3474085.3478557)) | Hao Lou, Heng Huang, Chao-En Xiao, and Xin Jin | Proceedings of the 29th ACM International Conference on Multimedia |
| 18 | 2019 | 0.8 | Virtual Portraitist ([link](https://doi.org/10.1145/3288760)) | Chuan-Shen Hu, Yi-Tsung Hsieh, Hsiao-Wei Lin, and Mei-Chen Yeh | ACM Transactions on Multimedia Computing, Communications, and Applications (TOMM) |
| 19 | 2018 | 0.9 | Selfie Guidance System in Good Head Postures ([link](https://www.semanticscholar.org/paper/fe3a7888c192ae4131b2aaf5b825bc0dc27dbca7)) | Nai-Hui Fang, Haoran Xie, and T. Igarashi | IUI Workshops |
| 20 | 2017 | 0.6 | Head Pose Recommendation for Taking Good Selfies ([link](https://doi.org/10.1145/3132515.3132518)) | Yi-Tsung Hsieh and Mei-Chen Yeh | Proceedings of the Workshop on Multimodal Understanding of Social, Affective and Subjective Attributes |
| 21 | 2020 | 0.8 | Photo Stand-Out: Photography with Virtual Character ([link](https://doi.org/10.1145/3394171.3413957)) | Yujia Wang, Sifan Hou, Bing Ning, and Wei Liang | Proceedings of the 28th ACM International Conference on Multimedia |
| 22 | 2023 |  | Poze with Vogue ([link](https://doi.org/10.1109/ICCCNT56998.2023.10306728)) | S. Agrawal, R. Tripathi, Jai Kishan, and M. Agarwal | 2023 14th International Conference on Computing Communication and Networking Technologies (ICCCNT) |
| 23 | 2017 | 1.9 | Guided Selfies using Models of Portrait Aesthetics ([link](https://doi.org/10.1145/3064663.3064700)) | Qi-Fan Li and Daniel Vogel | Proceedings of the 2017 Conference on Designing Interactive Systems |
| 24 | 2014 | 1.5 | Virtual Portraitist: Aesthetic Evaluation of Selfies Based on Angle ([link](https://doi.org/10.1145/2647868.2656401)) | Mei-Chen Yeh and Hsiao-Wei Lin | Proceedings of the 22nd ACM international conference on Multimedia |
| 25 | 2019 | 1.0 | Pose-Based Composition Improvement for Portrait Photographs ([link](https://doi.org/10.1109/TCSVT.2018.2817231)) | Xiaoyan Zhang et al. | IEEE Transactions on Circuits and Systems for Video Technology |
| 26 | 2023 |  | Fashion-model pose recommendation and generation using Machine Learning ([link](https://doi.org/10.48550/arXiv.2303.08660)) | Vijitha Kannumuru et al. | ArXiv |
| 27 | 2015 | 1.0 | Where2Stand ([link](https://doi.org/10.1145/2770879)) | Yinting Wang et al. | ACM Transactions on Intelligent Systems and Technology (TIST) |
| 28 | 2017 | 0.1 | Pose-based composition improvement for portrait photographs ([link](https://doi.org/10.1109/ICASSP.2017.7952499)) | Xiaoyan Zhang, K. L. Chan, and Martin Constable | 2017 IEEE International Conference on Acoustics, Speech and Signal Processing (ICASSP) |
| 29 | 2026 |  | PhotoMaster: Learning Holistic Capture-Time Decisions for Guided Photography Reshooting ([link](https://doi.org/10.1145/3842543)) | Zian Qian et al. | ACM Transactions on Graphics (TOG) |
| 30 | 2024 | 2.1 | PhotoBot: Reference-Guided Interactive Photography via Natural Language ([link](https://doi.org/10.1109/IROS58592.2024.10801790)) | Oliver Limoyo, J. Li, D. Rivkin, Jonathan Kelly, and Gregory Dudek | 2024 IEEE/RSJ International Conference on Intelligent Robots and Systems (IROS) |
| 31 | 2025 |  | PSFD-Net: A Multi-Task Framework for Recommending Portrait Position, Size, Field of View, and Depth of Field Based on Background ([link](https://doi.org/10.1109/ICVRV67992.2025.00066)) | Duhe Wang et al. | 2025 International Conference on Virtual Reality and Visualization (ICVRV) |
| 32 | 2025 | 14 | The Photographer’s Eye: Teaching Multimodal Large Language Models to See and Critique like Photographers ([link](https://doi.org/10.1109/CVPR52734.2025.02310)) | Dai-Qing Qi et al. | 2025 IEEE/CVF Conference on Computer Vision and Pattern Recognition (CVPR) |
| 33 | 2019 | 3.4 | PicMe: Interactive Visual Guidance for Taking Requested Photo Composition ([link](https://doi.org/10.1145/3290605.3300625)) | Minju Kim and Jungjin Lee | Proceedings of the 2019 CHI Conference on Human Factors in Computing Systems |
| 34 | 2023 | 0.3 | Where2Stand: Toward a Framework for Portrait Position Recommendation in Photography ([link](https://doi.org/10.1109/ACCESS.2023.3322363)) | Zhenquan Shi et al. | IEEE Access |
| 35 | 2018 | 1.6 | A Spring-Electric Graph Model for Socialized Group Photography ([link](https://doi.org/10.1109/TMM.2017.2750420)) | Y. Rawat, Ming-Li Song, and Mohan Kankanhalli | IEEE Transactions on Multimedia |
| 36 | 2014 | 1.1 | Finding your spot: A photography suggestion system for placing human in the scene ([link](https://doi.org/10.1109/ICIP.2014.7025111)) | Shuang Ma, Yang-Yu Fan, and Chang Wen Chen | 2014 IEEE International Conference on Image Processing (ICIP) |
| 37 | 2012 | 5.1 | OSCAR: On-Site Composition and Aesthetics Feedback Through Exemplars for Photographers ([link](https://doi.org/10.1007/s11263-011-0478-3)) | Lei Yao, Poonam Suryanarayan, Mu Qiao, J. Z. Wang, and Jia Li | International Journal of Computer Vision |
| 38 | 2023 |  | Virtual group photography based on scene and person perception ([link](https://doi.org/10.1016/j.heliyon.2023.e23568)) | Zhenquan Shi et al. | Heliyon |
| 39 | 2026 |  | Vision-Language Models with In-Context Learning for In-Camera Portrait Composition Guidance ([link](https://doi.org/10.1145/3830397.3841846)) | Duo-Tun Wang et al. | Adjunct Proceedings of the 39th Annual ACM Symposium on User Interface Software and Technology |
| 40 | 2015 | 2.9 | Context-Aware Photography Learning for Smart Mobile Devices ([link](https://doi.org/10.1145/2808199)) | Y. Rawat and Mohan Kankanhalli | ACM Transactions on Multimedia Computing, Communications, and Applications (TOMM) |
| 41 | 2025 | 4.5 | Towards Smart Point-and-Shoot Photography ([link](https://doi.org/10.1109/CVPR52734.2025.02630)) | Jia-Wang Li, Fei Zhou, Zhipeng Zhong, Jiong-Zhi Lin, and G. Qiu | 2025 IEEE/CVF Conference on Computer Vision and Pattern Recognition (CVPR) |
| 42 | 2025 |  | Interaction Techniques for Taking Selfies: A Review ([link](https://doi.org/10.1080/10447318.2025.2513582)) | Shao-Wei Chu and Hua-Wei Tu | International Journal of Human–Computer Interaction |
| 43 | 2025 | 14 | PhotoFramer: Multi-modal Image Composition Instruction ([link](https://doi.org/10.48550/arXiv.2512.00993)) | Zhi-Yuan You et al. | Computer Vision and Pattern Recognition |
| 44 | 2014 | 0.1 | Taking good selfies on your phone ([link](https://doi.org/10.1145/2647868.2654865)) | Mei-Chen Yeh and Hsiao-Wei Lin | Proceedings of the 22nd ACM international conference on Multimedia |
| 45 | 2026 |  | PoseMate: A Conceptual Framework for AI-Generated Socially Driven Pose Guidance for Gen Z Photo-Taking ([link](https://doi.org/10.15187/adr.2026.05.39.2.77)) | Nur Izzatty Binti Mohamad Jamal and Bokyung Lee | Archives of Design Research |
| 46 | 2026 | 3.1 | PortraitCraft: A Benchmark for Portrait Composition Understanding and Generation ([link](https://doi.org/10.48550/arXiv.2604.03611)) | Yu-Yang Sha et al. | ArXiv |
| 47 | 2022 | 0.8 | Optimal Composition Recommendation for Portrait Photography ([link](https://doi.org/10.1145/3550082.3564206)) | Xue Song, Jia-Liang Pan, Fu-Zhang Wu, and Wei-Ming Dong | SIGGRAPH Asia 2022 Posters |
| 48 | 2013 | 1.1 | Where should I stand? Learning based human position recommendation for mobile photographing ([link](https://doi.org/10.1007/s11042-012-1343-2)) | Peng-Fei Xu, Hong-Xun Yao, R. Ji, Xian-Ming Liu, and Xiao-Shuai Sun | Multimedia Tools and Applications |
| 49 | 2022 | 0.2 | Aesthetic Language Guidance Generation of Images Using Attribute Comparison ([link](https://doi.org/10.48550/arXiv.2208.04740)) | Xin Jin et al. | ArXiv |
| 50 | 2010 | 9.3 | Learning to photograph ([link](https://doi.org/10.1145/1873951.1873992)) | Bin Cheng, Bing-Bing Ni, S. Yan, and Q. Tian | Proceedings of the 18th ACM international conference on Multimedia |
| 51 | 2016 |  | Improving Selfie Aesthetics with Interactive Guidance based on Empirical Models ([link](https://www.semanticscholar.org/paper/c3f67662c93f2f458009f80d6dd0e056ed8a8645)) | Qi-Fan Li |  |
| 52 | 2011 | 0.9 | Personalized portraits ranking ([link](https://doi.org/10.1145/2072298.2071993)) | Lei Huang, Tian Xia, Ji Wan, Yong-Dong Zhang, and Shou-Xun Lin | Proceedings of the 19th ACM international conference on Multimedia |
| 53 | 2022 |  | A Pose-based Image Searching using Computer Vision and Post-Estimate ([link](https://doi.org/10.5121/csit.2022.120716)) | Han-Chi Wang and Yu Sun | Data Mining and Machine Learning |
| 54 | 2015 | 1.9 | Real-time Guidance Camera Interface to Enhance Photo Aesthetic Quality ([link](https://doi.org/10.1145/2702123.2702418)) | Yan Xu, Joshua Ratcliff, James J. Scovell, Gheric Speiginer, and Ronald T. Azuma | Proceedings of the 33rd Annual ACM Conference on Human Factors in Computing Systems |
| 55 | 2013 | 5.2 | PoseShop: Human Image Database Construction and Personalized Content Synthesis ([link](https://doi.org/10.1109/TVCG.2012.148)) | Tao Chen et al. | IEEE Transactions on Visualization and Computer Graphics |
| 56 | 2026 | 1.3 | How to Take a Memorable Picture? Empowering Users with Actionable Feedback ([link](https://doi.org/10.48550/arXiv.2602.21877)) | Francesco Laiti, Davide Talon, Jacopo Staiano, and E. Ricci | Computer Vision and Pattern Recognition |
| 57 | 2020 | 5.3 | Adaptive Photographic Composition Guidance ([link](https://doi.org/10.1145/3313831.3376635)) | J. E. et al. | Proceedings of the 2020 CHI Conference on Human Factors in Computing Systems |
| 58 | 2021 | 2.7 | Interpretable Aesthetic Analysis Model for Intelligent Photography Guidance Systems ([link](https://doi.org/10.1145/3490099.3511155)) | Xiaoran Wu | Proceedings of the 27th International Conference on Intelligent User Interfaces |

### Paper Details

1\. · 100% match · 2025\
**InstaPose: Scene-Aware Pose Recommendation via Vision Transformers and Diversity-Optimized Reranking** ([link](https://doi.org/10.1109/ICCVW69036.2025.00286))\
Yunkai Ji and I-Han Hsiao\
*2025 IEEE/CVF International Conference on Computer Vision Workshops (ICCVW)* · Oct 19, 2025 · 0 citations

> Pose recommendation systems have traditionally focused on structured activities such as yoga or sports, where the goal is to correct or refine well-defined movements. However, such systems are not adapted to the spontaneous and dynamic nature of photography in tourism or any social environments. To address this limitation, we propose InstaPose, a real-time, context-aware framework that delivers photogenic pose suggestions conditioned on scene content. Additionally, to supply dynamic, diverse pose recommendations, we also curate a sizable dataset of 247,201 images of single-person photographs collected via a multi-stage pipeline that combines object masks with MediaPipe land-marks to ensure full-body visibility and adequate subject scale. By leveraging this dataset along with the representational power of ViT-L/16 embeddings, our method achieves top-1 accuracies of 85.4% on the customized Unsplash-13 real-world scene retrieval benchmark. The result surpasses the strongest CNN baseline (ResNet-152) by 28%. The retrieved poses are then reranked by a greedy Determinantal Point Process (DPP), boosting intra-list diversity by 22.1% while maintaining relevance loss below 0.3% in nDCG. Moreover, a lightweight pose-correction module converts the selected recommendation into concise textual guidance (e.g. “raise right hand next to head”). The entire pipeline executes in 2–3 seconds on a consumer-grade CPU and GPU backend and sends results to an Android phone fron-tend. This work demonstrates InstaPose’s practicality as an interactive, scene-aware assistant for aesthetically pleasing photography.

------------------------------------------------------------------------

2\. · 100% match · 2026 · 4.0 cit/yr\
**ShutterMuse: Capture-Time Photography Guidance with MLLMs** ([link](https://doi.org/10.48550/arXiv.2606.25763))\
Jiayu Li et al.\
*ArXiv* · Jun 24, 2026 · 2 citations

> Real-world photography requires capture-time guidance for both camera framing and subject pose. Yet existing aesthetic cropping benchmarks mainly evaluate post-hoc crop prediction and overlook subject-side recommendations, leaving the capture-time guidance capabilities of multimodal large language models (MLLMs) underexplored. To address this gap, we introduce CaptureGuide-Bench, a benchmark with two complementary tasks: photographer-side composition decision and refinement, and subject-side scene-conditioned pose recommendation. Our evaluation reveals limitations: general-purpose MLLMs can make composition decisions but lack precise refinement localization, while specialized aesthetic cropping models localize crops effectively but are limited to refinement; neither provides actionable pose guidance. To support model development, we further construct CaptureGuide-Dataset, comprising 130K samples with textual rationales and structured visual annotations, and develop ShutterMuse, a unified MLLM trained with supervised and reinforcement fine-tuning. Experiments on CaptureGuide-Bench show that ShutterMuse achieves the best overall photographer-side performance among evaluated baselines and competitive subject-side pose recommendation with substantially lower inference cost, demonstrating the potential of MLLMs as interactive assistants for photography during image capture.

------------------------------------------------------------------------

3\. · 100% match · 2018 · 0.1 cit/yr\
**InspireMePosing: Learn Pose and Composition from Portrait Examples** ([link](https://doi.org/10.2312/PG.20181274))\
B. Sheng et al.\
*Pacific Conference on Computer Graphics and Applications* · Oct 8, 2018 · 1 citations

> Since people tend to build relationship with others by personal photography, capturing high quality photographs on mobile device has become a strong demand. We propose a portrait photography guidance system to guide user’s photographing. We consider current scene image as our input and find professional photograph examples with similar aesthetic features for it. Deep residual network is introduced to gather scene classification information and represent common photograph rules by features, and random forest is adopted to establishing mapping relations between extracted features and examples. Besides, we implement our guidance system on a camera application and evaluate it by user study.

------------------------------------------------------------------------

4\. · 100% match · 2014 · 2.1 cit/yr\
**Pose Maker: A Pose Recommendation System for Person in the Landscape Photographing** ([link](https://doi.org/10.1145/2647868.2655053))\
Shuang Ma, Yang-Yu Fan, and Chang Wen Chen\
*Proceedings of the 22nd ACM international conference on Multimedia* · Nov 3, 2014 · 25 citations

> To pose like a fashion model and to take professional grade photo are always two challenging tasks, especially for novice users. Pose Maker, an innovative system for pose and photo composition recommendation and synthesis, is developed in this work. Given a user-provided clothing color and gender, this system shall not only offer some suitable poses, but also assist users to take high visual quality photos by generating the visual effect of person in the landscape pictures. To recommend poses, we first propose a view specific professional learning model to help users select several compatible poses for a given image. Based on selection results, a hierarchical pose image synthesis module is designed to synthesize the selected poses along with the scene to be captured in the most suitable position and size taking into consideration several important factors in picture composition, including aesthetic photography principles, color harmony and focal length parameters. Extensive experimental evaluations and analysis on test images of various conditions demonstrate the effectiveness of the proposed system.

------------------------------------------------------------------------

5\. · 100% match · 2013 · 1.1 cit/yr\
**Data-driven suggestions for portrait posing** ([link](https://doi.org/10.1145/2542355.2542391))\
H. Fu, Xiaoguang Han, and Quoc Huy Phan\
*SIGGRAPH Asia 2013 Technical Briefs* · Nov 19, 2013 · 14 citations

> Next to lighting, posing is the most challenging aspect of portrait photography. A commonly adopted solution is to learn by example, which is beneficial for both trained photographers and novice users, especially when subjects have no clue about how to pose themselves. A collection of portrait images by professionals (e.g., \[Perkins 2009\]) provides a resource for photographers seeking inspiration for their own work. Such handful posing references (e.g., Posing App) have also been made available to smartphone platforms, which offer the unique possibility of directly overlaying camera view with a reference pose as visual guidance.

------------------------------------------------------------------------

6\. · 100% match · 2017 · 0.8 cit/yr\
**Intelligent Portrait Composition Assistance: Integrating Deep-learned Models and Photography Idea Retrieval** ([link](https://doi.org/10.1145/3126686.3126710))\
F. Farhat, Mohammad Mahdi Kamani, Sahil Mishra, and J. Z. Wang\
*Proceedings of the on Thematic Workshops of ACM Multimedia 2017* · Oct 23, 2017 · 7 citations

> Retrieving photography ideas corresponding to a given location facilitates the usage of smart cameras, where there is a high interest among amateurs and enthusiasts to take astonishing photos at anytime and in any location. Existing research captures some aesthetic techniques and retrieves useful feedbacks based on one technique. However, they are restricted to a particular technique and the retrieved results have room to improve as they are confined to the quality of the query. There is a lack of a holistic framework to capture important aspects of a given scene and help a novice photographer by informative feedback to take a better shot in his/her photography adventure. This work proposes an intelligent framework of portrait composition using our deep-learned models and image retrieval methods. A highly-rated web-crawled portrait dataset is exploited for retrieval purposes. Our framework detects and extracts ingredients of a given scene representing as a correlated semantic model. It then matches extracted semantics with the dataset of aesthetically composed photos to investigate a ranked list of photography ideas, and gradually optimizes the human pose and other artistic aspects of the composed scene supposed to be captured. The conducted user study demonstrates that our approach is more helpful than other feedback retrieval systems.

------------------------------------------------------------------------

7\. · 100% match · 2025\
**PAGD: Pose-Aesthetic Guided Dual-Stage Framework for Pose Recommendation and Beautification** ([link](https://doi.org/10.1145/3746278.3759383))\
Xianglong Zeng, Xin Jin, Chen-Feng Du, and Duhe Wang\
*Proceedings of the 3rd International Workshop on Multimedia Content Generation and Evaluation: New Methods and Practice* · Oct 26, 2025 · 0 citations

> During the photo-taking process, ordinary users often struggle to find suitable poses, resulting in rigid or aesthetically unappealing images. This issue is particularly prominent in social media, portrait photography, and related fields. Existing methods still exhibit significant limitations: (1) The lack of an efficient attribute-aware pose recommendation fails to adequately account for both user attributes (e.g., gender, age, clothing style) and pose aesthetics principles, thereby limiting the precise selection of optimal poses; (2) During pose transfer, the generated results suffer from deficiencies in fidelity and completeness, particularly in critical details such as background consistency and facial features, which compromises their practical applicability and reference value. To address these challenges, we propose a ‘’Pose Aesthetics-Guided Dual-Stage Framework’’, which jointly optimizes pose recommendation and pose generation to enhance the user experience. In the first stage, we develop a multi-dimensional pose aesthetics scoring model based on Graph Convolutional Networks (GCNs). By integrating user attributes with aesthetics scores annotated by professional photographers, we design an attribute-aware pose recommendation algorithm to accurately retrieve candidate poses from a high-quality pose database. In the second stage, we introduce a detail-sensitive diffusion-based pose transfer model, which adapts the recommended pose to the target user’s image. To address background inconsistencies caused by pose transformation, we incorporate a CLIP-VAE-based background completion mechanism to fill missing regions while utilizing a Face Encoder to ensure facial realism and identity consistency. Experimental results demonstrate that our proposed framework achieves superior recommendation accuracy and generation quality on real-world user datasets, significantly outperforming existing methods across multiple evaluation metrics. This study provides a novel solution for attribute-aware pose recommendation and beautification, offering an effective way to enhance the user’s photography experience while advancing research in pose aesthetics and generative models.

------------------------------------------------------------------------

8\. · 100% match · 2023 · 42 cit/yr\
**PhotoHelper: Portrait Photographing Guidance Via Deep Feature Retrieval and Fusion** ([link](https://doi.org/10.1109/TMM.2022.3144890))\
Nan Jiang, B. Sheng, Ping Li, and Tong-Yee Lee\
*IEEE Transactions on Multimedia* · 160 citations

> We introduce a new photographing guidance (PhotoHelper) for amateur photographers to enhance their portrait photo quality using deep feature retrieval and fusion. In our model, we comprehensively integrate empirical aesthetic rules, traditional machine learning algorithms and deep neural networks to extract different kinds of features in both color and space aspects. With these features, we build a modified random forest with a structured photograph collection to identify types of photos. We also define the composition matching score to measure the similarity between the given photo and the reference photo. By combining all of the above processes, a one-stop deep portrait photographing guidance is constructed to provide users with professional reference photographs that are similar to the current scene and automatically generate spatial composition guidance according to the user-selected reference photo. Experiments and evaluations show that the aesthetic quality of portrait photos can be significantly improved via the composition guidance of our photographing guidance approach.

------------------------------------------------------------------------

9\. · 100% match · 2026 · 2.0 cit/yr\
**Before the Shutter: Aesthetic and Actionable Portrait Photography Planning in 3D Scenes** ([link](https://doi.org/10.48550/arXiv.2605.30318))\
Ruixia Jiang and Chang-Wen Chen\
*ArXiv* · May 28, 2026 · 1 citations

> Portrait photography is largely decided before the shutter opens: the subject’s pose, the camera configuration, and the lighting devices must be coordinated within the surrounding 3D scene. In contrast, most existing computational methods focus on post-production in 2D image space, such as retouching, relighting, or editing images that already exist; pre-capture photographic planning remains largely unexplored. We introduce 3D aesthetic portrait planning, the task of generating human pose, camera, lighting, and exposure plans that produce visually compelling portraits while satisfying geometric and photometric feasibility in a 3D scene. Our approach builds a Photographic Scene Graph that represents scene affordances, subject-scene relations, and portrait-relevant lighting structure. Built on this representation, we perform aesthetic-guided comparative planning over previous attempts and current viewfinder observations. Experiments across diverse indoor and outdoor scenes show that our method produces portraits preferred by human raters and MLLM evaluators over competitive baselines, while maintaining high physical plausibility. Together, our results suggest a path from post-capture correction toward pre-capture computational portrait planning. Project repository: https://github.com/songrise/Before-the-Shutter

------------------------------------------------------------------------

10\. · 100% match · 2018 · 0.5 cit/yr\
**CAPTAIN: Comprehensive Composition Assistance for Photo Taking** ([link](https://doi.org/10.1145/3462762))\
F. Farhat, Mohammad Mahdi Kamani, and J. Z. Wang\
*ACM Transactions on Multimedia Computing, Communications, and Applications (TOMM)* · Nov 10, 2018 · 4 citations

> Many people are interested in taking astonishing photos and sharing them with others. Emerging high-tech hardware and software facilitate the ubiquitousness and functionality of digital photography. Because composition matters in photography, researchers have leveraged some common composition techniques, such as the rule of thirds and the perspective-related techniques, in providing photo-taking assistance. However, composition techniques developed by professionals are far more diverse than well-documented techniques can cover. We present a new approach to leverage the underexplored photography ideas, which are virtually unlimited, diverse, and correlated. We propose a comprehensive fork-join framework, named CAPTAIN (Composition Assistance for Photo Taking), to guide a photographer with a variety of photography ideas. The framework consists of a few components: integrated object detection, photo genre classification, artistic pose clustering, and personalized aesthetics-aware image retrieval. CAPTAIN is backed by a large managed dataset crawled from a Website with ideas from photography enthusiasts and professionals. The work proposes steps to decompose a given amateurish shot into composition ingredients and compose them to bring the photographer a list of useful and related ideas. The work addresses personal preferences for composition by presenting a user-specified preference list of photography ideas. We have conducted many experiments on the newly proposed components and reported findings. A user study demonstrates that the work is useful to those taking photos.

------------------------------------------------------------------------

11\. · 100% match · 2025 · 0.7 cit/yr\
**Poster: InstaPose: Dynamic Photography Feedback via Adaptive Pose Recommendation System** ([link](https://doi.org/10.1145/3711875.3734571))\
Yunkai Ji and I-Han Hsiao\
*Proceedings of the 23rd Annual International Conference on Mobile Systems, Applications and Services* · Jun 23, 2025 · 1 citations

> Many pose recommendation applications have been proposed and studied, primarily focusing on providing exercise feedback and fine-tuning postures to enhance precision for skill acquisition. These applications often utilize pose extraction and identification to help users perfect their form, whether in yoga, fitness routines, or other sports activities. However, these specialized applications are not generalizable for leisure use, such as capturing a photogenic or novel pose in front of an iconic tourist attraction. To address this issue, we present InstaPose, a mobile-friendly framework that delivers real-time pose recommendation and correction feedback. The core of our approach leverages Mobile Vision Transformers (MobileViT) to retrieve refined pose images from our dataset by matching the background context of the input photo. In addition, the proposed model outperforms VGG16 on our newly curated, large-scale high-quality dataset. This demonstrates the potential of our approach for real-time mobile pose guidance.

------------------------------------------------------------------------

12\. · 100% match · 2023 · 1.0 cit/yr\
**Human Pose Recommendation and Professionalization** ([link](https://doi.org/10.1145/3607541.3616814))\
Xin Jin, Chen-Yu Fan, Biao Wang, Chao-En Xiao, and Chao Xia\
*Proceedings of the 1st International Workshop on Multimedia Content Generation and Evaluation: New Methods and Practice* · Oct 29, 2023 · 3 citations

> Thanks to the proliferation of smartphones, taking photos is a breeze. Embarrassingly, we often find it difficult to strike a proper pose due to a lack of professional photography knowledge or guidance. The resulting photos are less than satisfactory. Nowadays, there exist plenty of scenarios where the original person images need to be automatically modified, such as social-media apps and photo-sharing sites. To solve this problem, we introduce a two-stage framework for human pose recommendation and professionalization. This novel pose-guided person image generation task is to transform a source person image to a professional pose. First, the Pose Recommendation Stage, then Reposing Stage. In the recommendation stage, a dataset of professional person pose images (Human Posture Recommendation Templates, HPRT) is first collected. And we propose human posture recommendation algorithm. Given a source person image, our algorithm can find some proper reference posture images in this shooting scene from the collected template dataset. Then, in reposing stage, we propose a pose-conditioned transformer-based StyleGAN generator to translate the source person image to the reference posture. Also, to make the image more realistic, we add completion operation. So our work can automatic modify the person pose in the image with more professional one without any manual operations. Qualitative and quantitative evaluations show that our two-stage framework can solve such task well.

------------------------------------------------------------------------

13\. · 100% match · 2017 · 1.7 cit/yr\
**Discovering Triangles in Portraits for Supporting Photographic Creation** ([link](https://doi.org/10.1109/TMM.2017.2740026))\
Siqiong He, Zi-Han Zhou, F. Farhat, and J. Z. Wang\
*IEEE Transactions on Multimedia* · Aug 15, 2017 · 16 citations

> Incorporating the concept of triangles in photos is an effective composition technique used by professional photographers for making pictures more interesting or dynamic. Information on the locations of the embedded triangles is valuable for comparing the composition of portrait photos which can be further leveraged by a retrieval system or used by the photographers. This paper presents a system to automatically detect embedded triangles in portrait photos. The problem is challenging because the triangles used in portraits are often not clearly defined by straight lines. The system first extracts a set of filtered line segments as candidate triangle sides and then utilizes a modified random sample consensus algorithm to fit triangles onto the set of line segments. We propose two metrics Continuity Ratio and Total Ratio to evaluate the fitted triangles; those with high fitting scores are taken as detected triangles. Experimental results have demonstrated high accuracy in locating preeminent triangles in portraits without dependence on the camera or lens parameters. To demonstrate the benefits of our method to digital photography we have developed two novel applications that aim to help users compose high-quality photos. In the first application we develop a human position and pose recommendation system by retrieving and presenting compositionally similar photos taken by competent photographers. The second application is a novel sketch-based triangle retrieval system which searches for photos containing a specific triangular configuration. User studies have been conducted to validate the effectiveness of these approaches.

------------------------------------------------------------------------

14\. · 100% match · 2015 · 0.4 cit/yr\
**Strategy for aesthetic photography recommendation via collaborative composition model** ([link](https://doi.org/10.1049/iet-cvi.2014.0276))\
Yan-Hao Zhang et al.\
*IET Comput. Vis.* · Sep 17, 2015 · 4 citations

> In this study, the authors propose a collaborative composition model for automatically recommending suitable positions and poses in the scene of photography taken by amateurs. By analysing aesthetic-aware features, the authors’ strategy jointly takes attention and geometry composition into account to learn the aesthetic manifestation knowledge of professional photographers. Firstly, aesthetic composition representation exploits the strength of visual saliency to explicitly encode the spatial correlation of the professional photos. Secondly, l2 regularised least square is adopted to constrain the representation coefficients, which provides a fast solution in selecting aesthetic candidates collaboratively. In addition, a novel confidence measure scheme is further designed based on reconstruction errors and the reference photos are updated adaptively according to the composition rules. Both qualitative and quantitative evaluations show that the model performs well for the portrait photographing recommendation.

------------------------------------------------------------------------

15\. · 100% match · 2012 · 1.1 cit/yr\
**Aesthetic composition represetation for portrait photographing recommendation** ([link](https://doi.org/10.1109/ICIP.2012.6467469))\
Yan-Hao Zhang, Xiao-Shuai Sun, Hong-Xun Yao, Lei Qin, and Qingming Huang\
*2012 19th IEEE International Conference on Image Processing* · Sep 1, 2012 · 15 citations

> In this paper, we present an intelligent portrait photographing framework for automatically recommending the suitable positions and poses in the scene of photography taken by amateurs. By analyzing aesthetic characteristics features, we propose a solution by constructing aesthetic composition representation which covers the attention composition and geometry composition to identify the underlying technique of professional photographer. First, we extract the attention composition feature of the professional photo by utilizing a visual saliency model. Then, a geometry composition feature is also presented to learn the spatial correlation. Finally, composition rules are applied to make appropriate pose and position. Experiments show our aesthetic composition representation performs well for portrait photographing recommendation.

------------------------------------------------------------------------

16\. · 100% match · 2018 · 1.3 cit/yr\
**Adaptive recommendation for photo pose via deep learning** ([link](https://doi.org/10.1007/s11042-018-5705-2))\
Tong Hao, Qian Wang, Dan Wu, and Jin-Sheng Sun\
*Multimedia Tools and Applications* · Feb 15, 2018 · 11 citations

------------------------------------------------------------------------

17\. · 100% match · 2021 · 2.5 cit/yr\
**Aesthetic Evaluation and Guidance for Mobile Photography** ([link](https://doi.org/10.1145/3474085.3478557))\
Hao Lou, Heng Huang, Chao-En Xiao, and Xin Jin\
*Proceedings of the 29th ACM International Conference on Multimedia* · Oct 17, 2021 · 13 citations

> Nowadays, almost everyone can shoot photos using smart phones. However, not everyone can take good photos. We propose to use computational aesthetics to automatically teach people without photography training to take excellent photos. We present Aesthetic Dashboard: a system of rich aesthetic evaluation and guidance for mobile photography. We take 2 most used types of photos: landscapes and portraits into consideration. When people take photos in the preview mode, for landscapes, we show the overall aesthetic score and scores of 3 basic attributes: light, composition and color usage. Meanwhile, the matching scores of the 3 basic attributes of current preview to typical templates are shown, which can help users to adjust 3 basic attributes accordingly. For portraits, besides the above basic attributes, the facial appearance, the guidance of face light, body pose and the garment color are also shown to the users. This is the first system that can teach mobile users to shoot good photos in the form of aesthetic dashboard, through which, users can adjust several aesthetic attributes to take good photos easily.

------------------------------------------------------------------------

18\. · 100% match · 2019 · 0.8 cit/yr\
**Virtual Portraitist** ([link](https://doi.org/10.1145/3288760))\
Chuan-Shen Hu, Yi-Tsung Hsieh, Hsiao-Wei Lin, and Mei-Chen Yeh\
*ACM Transactions on Multimedia Computing, Communications, and Applications (TOMM)* · Jan 24, 2019 · 6 citations

> Smart photography carries the promise of quality improvement and functionality extension in making aesthetically appealing pictures. In this article, we focus on self-portrait photographs and introduce new methods that guide a user in how to best pose while taking a selfie. While most of the current solutions use a post processing procedure to beautify a picture, the developed tool enables a novel function of recommending a good look before the photo is captured. Given an input face image, the tool automatically estimates the pose-based aesthetic score, finds the most attractive angle of the face, and suggests how the pose should be adjusted. The recommendation results are determined adaptively to the appearance and initial pose of the input face. We apply a data mining approach to find distinctive, frequent itemsets and association rules from online profile pictures, upon which the aesthetic estimation and pose recommendation methods are developed. A simulated and a real image set are used for experimental evaluation. The results show the proposed aesthetic estimation method can effectively select user-favorable photos. Moreover, the recommendation performance for the vertical adjustment is moderately related to the degree of conformity among the professional photographers’ recommendations. This study echoes the trend of instant photo sharing, in which a user takes a picture and then immediately shares it on a social network without engaging in tedious editing.

------------------------------------------------------------------------

19\. · 91% match · 2018 · 0.9 cit/yr\
**Selfie Guidance System in Good Head Postures** ([link](https://www.semanticscholar.org/paper/fe3a7888c192ae4131b2aaf5b825bc0dc27dbca7))\
Nai-Hui Fang, Haoran Xie, and T. Igarashi\
*IUI Workshops* · 8 citations

> Taking selfies has become a popular and pervasive activity on smart mobile devices nowadays. However, it is still difficult for the average user to take a good selfie, which is a time-consuming and tedious task on normal mobile devices, especially for those who are not good at selfies. In order to reduce the difficulty of taking good selfies, this work proposes an interactive selfie application developed with multiple user interfaces to improve user satisfaction when taking selfies. Our proposed system helps average users take selfies by providing visual and voice guidance interfaces on the proper head postures to achieve good selfies. Preprocessing through crowdsourcing-based learning is utilized to evaluate the score space of possible head postures from hundreds of virtual selfies. For the interactive application, we adopt a geometric approach to estimate the current head posture of users. Our user studies show that the proposed selfie user interface can help common users taking good selfies and improve user satisfaction.

------------------------------------------------------------------------

20\. · 83% match · 2017 · 0.6 cit/yr\
**Head Pose Recommendation for Taking Good Selfies** ([link](https://doi.org/10.1145/3132515.3132518))\
Yi-Tsung Hsieh and Mei-Chen Yeh\
*Proceedings of the Workshop on Multimodal Understanding of Social, Affective and Subjective Attributes* · Oct 27, 2017 · 5 citations

> We present a head-pose recommendation system that guides a user in how to best pose while taking a selfie. Given an input face image, the system finds the most attractive angle of the face and suggests how the pose should be adjusted. The recommendation results are determined adaptively to the appearance and initial pose of the input face. The user study shows the recommendation performance of the system is moderately related to the degree of conformity among the photographers’ recommendations.

------------------------------------------------------------------------

21\. · 82% match · 2020 · 0.8 cit/yr\
**Photo Stand-Out: Photography with Virtual Character** ([link](https://doi.org/10.1145/3394171.3413957))\
Yujia Wang, Sifan Hou, Bing Ning, and Wei Liang\
*Proceedings of the 28th ACM International Conference on Multimedia* · Oct 12, 2020 · 5 citations

> In this paper, we propose a novel optimization framework to synthesize an aesthetic pose for the virtual character with respect to the presented user’s pose. Our approach applies aesthetic evaluation that exploits fully connected neural networks trained on example images. The aesthetic pose of the virtual character is obtained by optimizing a cost function that guides the rotation of each body joint angles. In our experiments, we demonstrate the proposed approach can synthesize poses for virtual characters according to user pose inputs. We also conducted objective and subjective experiments of the synthesized results to validate the efficacy of our approach.

------------------------------------------------------------------------

22\. · 79% match · 2023\
**Poze with Vogue** ([link](https://doi.org/10.1109/ICCCNT56998.2023.10306728))\
S. Agrawal, R. Tripathi, Jai Kishan, and M. Agarwal\
*2023 14th International Conference on Computing Communication and Networking Technologies (ICCCNT)* · Jul 6, 2023 · 0 citations

> We present a poze and attire recommendation system that guides a user in how to best pose while taking a picture and provides the best alternatives for their attire as well as for their poses. Given an input image the system provides most attractive poses and trending fashion attire. Recommendation results in the system are influenced by the appearance and initial pose of the input image. Additionally, the user study indicates that the performance of the recommendation system is moderately correlated with the degree of conformity among the recommendations provided by different photographers. This suggests that the system takes into account factors such as image appearance and pose to generate tailored recommendations. It likely analyzes these aspects to determine the most suitable suggestions for a given image. In this project we have used human pose estimation model that provides thirty-three body point coordinates of an individual in a particular image. We have used a dataset containing insights from images using the above stated model. We have used both supervised and unsupervised learning for getting the best suggestions according to the user. At present, there are many image editing tools that provides some filters, and image enhancement techniques that can be used to beautify the already clicked image but there is no such application that provides posture suggestions while capturing the image. Therefore, this application is the first one in the field.

------------------------------------------------------------------------

23\. · 77% match · 2017 · 1.9 cit/yr\
**Guided Selfies using Models of Portrait Aesthetics** ([link](https://doi.org/10.1145/3064663.3064700))\
Qi-Fan Li and Daniel Vogel\
*Proceedings of the 2017 Conference on Designing Interactive Systems* · Jun 10, 2017 · 18 citations

> We introduce techniques enabling interactive guidance for better self-portrait photos (“selfies”) using a smartphone cam- era. Aesthetic quality is estimated using empirical models for three parameterized composition principles: face size, face position, and lighting direction. The models are built using 2,700 crowdworker assessments of highly-controlled synthetic selfies. These are generated by manipulating a virtual camera and lighting when rendering a realistic 3D model of a human to methodically explore the parameter space. A camera application uses the models to estimate the aesthetic quality of a live selfie preview based on parameters measured by computer vision. The photographer is guided towards a better selfie by directional hints overlaid on the live preview. A study shows the technique provides a 26% increase in aesthetic quality compared to a standard camera application.

------------------------------------------------------------------------

24\. · 73% match · 2014 · 1.5 cit/yr\
**Virtual Portraitist: Aesthetic Evaluation of Selfies Based on Angle** ([link](https://doi.org/10.1145/2647868.2656401))\
Mei-Chen Yeh and Hsiao-Wei Lin\
*Proceedings of the 22nd ACM international conference on Multimedia* · Nov 3, 2014 · 18 citations

> This work addresses the Huawei Grand Challenge that seeks solutions of quality improvement and functionality extension in computational photography. We propose virtual portraitist-a new method that helps users take good selfies in angle. Dissimilar to current solutions that mostly use a post-processing step to fix a photograph, the proposed method enables a novel function of recommending a good look before the photo is captured. This is achieved by using an automatic approach for estimating the aesthetic quality score of a selfie based on angle. In particular, a set of distinctive patterns discovered from a collection of online profile pictures are combined with head pose and camera orientation to rate the quality of a selfie. Experiments validate the effectiveness of the approach.

------------------------------------------------------------------------

25\. · 73% match · 2019 · 1.0 cit/yr\
**Pose-Based Composition Improvement for Portrait Photographs** ([link](https://doi.org/10.1109/TCSVT.2018.2817231))\
Xiaoyan Zhang et al.\
*IEEE Transactions on Circuits and Systems for Video Technology* · Mar 1, 2019 · 8 citations

> This paper studies the composition in portrait paintings and develops an algorithm to improve the composition of portrait photographs based on example portrait paintings. A study of portrait paintings shows that the placement of the face and the figure is pose-related. Based on this observation, this paper develops an algorithm to improve the composition of a portrait photograph by learning the placement of the face and the figure from an example portrait painting. This example portrait painting is selected based on the similarity of its figure pose to that of the input photograph. This similarity measure is modeled as a graph matching problem. Finally, space cropping is performed using an optimization function to assign a similar location for each body part of the figure in the photograph with that of the figure in the example portrait painting. The experimental results demonstrate the effectiveness of the proposed method. A user study shows that the proposed pose-based composition improvement is preferred more than rule-based methods and learning-based methods.

------------------------------------------------------------------------

26\. · 65% match · 2023\
**Fashion-model pose recommendation and generation using Machine Learning** ([link](https://doi.org/10.48550/arXiv.2303.08660))\
Vijitha Kannumuru et al.\
*ArXiv* · Feb 19, 2023 · 0 citations

> Fashion-model pose is an important attribute in the fashion industry. Creative directors, modeling production houses, and top photographers always look for professional models able to pose. without the skill to correctly pose, their chances of landing professional modeling employment are regrettably quite little. There are occasions when models and photographers are unsure of the best pose to strike while taking photographs. This research concentrates on suggesting the fashion personnel a series of similar images based on the input image. The image is segmented into different parts and similar images are suggested for the user. This was achieved by calculating the color histogram of the input image and applying the same for all the images in the dataset and comparing the histograms. Synthetic images have become popular to avoid privacy concerns and to overcome the high cost of photoshoots. Hence, this paper also extends the work of generating synthetic images from the recommendation engine using styleGAN to an extent.

------------------------------------------------------------------------

27\. · 62% match · 2015 · 1.0 cit/yr\
**Where2Stand** ([link](https://doi.org/10.1145/2770879))\
Yinting Wang et al.\
*ACM Transactions on Intelligent Systems and Technology (TIST)* · Oct 7, 2015 · 11 citations

> People often take photographs at tourist sites and these pictures usually have two main elements: a person in the foreground and scenery in the background. This type of “souvenir photo” is one of the most common photos clicked by tourists. Although algorithms that aid a user-photographer in taking a well-composed picture of a scene exist \[Ni et al. 2013\], few studies have addressed the issue of properly positioning human subjects in photographs. In photography, the common guidelines of composing portrait images exist. However, these rules usually do not consider the background scene. Therefore, in this article, we investigate human-scenery positional relationships and construct a photographic assistance system to optimize the position of human subjects in a given background scene, thereby assisting the user in capturing high-quality souvenir photos. We collect thousands of well-composed portrait photographs to learn human-scenery aesthetic composition rules. In addition, we define a set of negative rules to exclude undesirable compositions. Recommendation results are achieved by combining the first learned positive rule with our proposed negative rules. We implement the proposed system on an Android platform in a smartphone. The system demonstrates its efficacy by producing well-composed souvenir photos.

------------------------------------------------------------------------

28\. · 62% match · 2017 · 0.1 cit/yr\
**Pose-based composition improvement for portrait photographs** ([link](https://doi.org/10.1109/ICASSP.2017.7952499))\
Xiaoyan Zhang, K. L. Chan, and Martin Constable\
*2017 IEEE International Conference on Acoustics, Speech and Signal Processing (ICASSP)* · Mar 5, 2017 · 1 citations

> This paper studies the composition of portrait paintings and develops an algorithm to improve the composition of portrait photographs. The study of portrait paintings shows that placement of the face and the figure in portrait paintings is pose-related. Based on this observation, this paper develops an algorithm to improve the composition of a portrait photograph by learning the placement of the face and the figure from an example portrait painting. The example portrait painting is selected based on the similarity of its figure pose to that of the input photograph. This similarity measure is modeled as a graph matching problem. Finally, space cropping is performed using an optimization function. Experimental results and a user study demonstrate that the proposed pose-based improvement is preferred more than rule-based methods.

------------------------------------------------------------------------

29\. · 54% match · 2026\
**PhotoMaster: Learning Holistic Capture-Time Decisions for Guided Photography Reshooting** ([link](https://doi.org/10.1145/3842543))\
Zian Qian et al.\
*ACM Transactions on Graphics (TOG)* · Nov 9, 2026 · 0 citations

> Capturing compelling photographs requires sequential capture-time decisions. However, existing guidance methods operate at the image level rather than modeling the decision process that diagnoses photographic dimensions (e.g., camera position, lighting) and resolves them into executable reshooting actions, offering limited actionable support for novices. We present PhotoMaster, a decision-driven multimodal framework for capture-time photography guidance. To model the decision-making process, we propose the Photography Decision Taxonomy (PDT) that defines photographic dimensions for diagnosing novice-captured photos and maps them to executable actions. To make this intuitive, PhotoMaster pairs these executable actions with a rendered visual target that previews the expected outcome. To learn this decision space, we introduce a two-fold data engine: Forward Decision Transfer distills professional photographers’ decisions from masterworks to casual shots, while Decision Inversion applies inverse capture decisions via camera-controllable world models, collectively yielding over 230K PDT-annotated triplets. Evaluations demonstrate PhotoMaster’s capability to produce expert-aligned diagnoses and highly preferred visual references, while a real-world user study confirms that novices achieve significantly better captures using our framework.

------------------------------------------------------------------------

30\. · 52% match · 2024 · 2.1 cit/yr\
**PhotoBot: Reference-Guided Interactive Photography via Natural Language** ([link](https://doi.org/10.1109/IROS58592.2024.10801790))\
Oliver Limoyo, J. Li, D. Rivkin, Jonathan Kelly, and Gregory Dudek\
*2024 IEEE/RSJ International Conference on Intelligent Robots and Systems (IROS)* · Jan 19, 2024 · 6 citations

> We introduce PhotoBot, a framework for fully automated photo acquisition based on an interplay between high-level human language guidance and a robot photographer. We propose to communicate photography suggestions to the user via reference images that are selected from a curated gallery. We leverage a visual language model (VLM) and an object detector to characterize the reference images via textual descriptions and then use a large language model (LLM) to retrieve relevant reference images based on a user’s language query through text-based reasoning. To correspond the reference image and the observed scene, we exploit pretrained features from a vision transformer capable of capturing semantic similarity across marked appearance variations. Using these features, we compute suggested pose adjustments for an RGB-D camera by solving a perspective-n-point (PnP) problem. We demonstrate our approach using a manipulator equipped with a wrist camera. Our user studies show that photos taken by PhotoBot are often more aesthetically pleasing than those taken by users themselves, as measured by human feedback. We also show that PhotoBot can generalize to other reference sources such as paintings.

------------------------------------------------------------------------

31\. · 52% match · 2025\
**PSFD-Net: A Multi-Task Framework for Recommending Portrait Position, Size, Field of View, and Depth of Field Based on Background** ([link](https://doi.org/10.1109/ICVRV67992.2025.00066))\
Duhe Wang et al.\
*2025 International Conference on Virtual Reality and Visualization (ICVRV)* · Dec 19, 2025 · 0 citations

> With the increasing popularity of mobile photography, existing photographic guidance tools struggle to meet the demands of high-quality shooting in complex backgrounds due to their limited understanding of background semantics and spatial structure. At present, most existing studies focus solely on regressing portrait coordinates and size, without considering the impact of field of view (FOV) and Depth of Field (DOF) on the aesthetic quality of images. Moreover, They overlook the interplay between these factors and portrait placement. To address these limitations, this paper constructs a professional portrait photography dataset that includes three types of FOVs—long shot, medium shot, and close-up. The dataset consists of background images without portrait, corresponding depth maps, and semantic segmentation maps. Building on this dataset, we propose a multi-task dual-backbone network architecture (PSFD-Net) to jointly recommend portrait position, size, FOV, and DOF. The architecture leverages dual-backbone feature extractors to capture both the semantic and spatial characteristics of the background, and facilitates effective information interaction through multi-stage feature fusion. In particular, we introduce an innovative portrait mask generation strategy to replace conventional coordinate regression, significantly enhancing the accuracy of the recommendations. Experimental results demonstrate that our approach outperforms existing methods in both objective metrics and subjective evaluations. This work significantly reduces the user’s decision-making burden while improving the aesthetic quality of the image.

------------------------------------------------------------------------

32\. · 49% match · 2025 · 14 cit/yr\
**The Photographer’s Eye: Teaching Multimodal Large Language Models to See and Critique like Photographers** ([link](https://doi.org/10.1109/CVPR52734.2025.02310))\
Dai-Qing Qi et al.\
*2025 IEEE/CVF Conference on Computer Vision and Pattern Recognition (CVPR)* · Jun 10, 2025 · 21 citations

> “While editing directly from life, photographers have found it too difficult to see simultaneously both the blue and the sky.”John Szarkowski, William Eggleston’s Guide 1Photographer and curator, Szarkowski insightfully revealed one of the notable gaps between general and aesthetic visual understanding: while the former focuses on identifying the factual element in an image (sky), the latter transcends such object identification, viewing it instead as an aesthetic component—a pure color block (blue). Such fundamental distinctions between general (detection, localization, etc.) and aesthetic (color, lighting, composition, etc.) visual understanding present a significant challenge for Multimodal Large Language Models (MLLMs). Although some recent works have made initial explorations, they are often limited to general and basic aesthetic commonsense. As a result, they frequently fall short in real-world scenarios (Fig. 1), which require extensive expertise—including photographic techniques, photo pre/post-processing knowledge, and more, to provide a detailed analysis and description. To fundamentally enhance the aesthetics understanding of MLLMs, we first introduce a novel dataset, PhotoCritique, derived from extensive discussions among professional photographers and enthusiasts, and characterized by the large scale, expertise, and diversity. Then, to better learn visual aesthetics from PhotoCritique, we furthur propose a novel model, PhotoEye, featuring a language-guided multi-view vision fusion mechanism to understand image aesthetics from multiple perspectives. Finally, we present a novel benchmark, PhotoBench, a comprehensive and professional benchmark for aesthetic visual understanding. On existing benchmarks and PhotoBench, our model demonstrates clear advantages over existing models.

------------------------------------------------------------------------

33\. · 45% match · 2019 · 3.4 cit/yr\
**PicMe: Interactive Visual Guidance for Taking Requested Photo Composition** ([link](https://doi.org/10.1145/3290605.3300625))\
Minju Kim and Jungjin Lee\
*Proceedings of the 2019 CHI Conference on Human Factors in Computing Systems* · May 2, 2019 · 26 citations

> PicMe is a mobile application that provides interactive on-screen guidance that helps the user take pictures of a composition that another person requires. Once the requester captures a picture of the desired composition and delivers it to the user (photographer), a 2.5D guidance system, called the virtual frame, guides the user in real-time by showing a three-dimensional composition of the target image (i.e., size and shape). In addition, according to the matching accuracy rate, we provide a small-sized target image in an inset window as feedback and edge visualization for further alignment of the detail elements. We implemented PicMe to work fully in mobile environments. We then conducted a preliminary user study to evaluate the effectiveness of PicMe compared to traditional 2D guidance methods. The results show that PicMe helps users reach their target images more accurately and quickly by giving participants more confidence in their tasks.

------------------------------------------------------------------------

34\. · 44% match · 2023 · 0.3 cit/yr\
**Where2Stand: Toward a Framework for Portrait Position Recommendation in Photography** ([link](https://doi.org/10.1109/ACCESS.2023.3322363))\
Zhenquan Shi et al.\
*IEEE Access* · 1 citations

> Composition layout is crucial in the portrait location recommendation of photography. The existing studies require both landscape background images and portrait foreground images, which limits the scope of practical applications. In this paper, we propose an end-to-end portrait location recommendation model, which mainly consists of three sub-networks: the first sub-networks is the portrait generation network, which generates relatively real portrait foreground images based on random input noise; the second sub-networks is the spatial transformation network, which mainly changes the size and location of the generated portrait based on the input landscape image; The third sub-networks is the compose network to generate a realistic portrait landscape image, which considers not only the correlation between the portrait foreground and the landscape background but also the overall composition aesthetics. Last, the proper standing position is obtained by computing the difference between the generated and input landscape images. We also construct a portrait landscape photo dataset PLDataset to train and verify our method. The experimental results on our dataset show that our proposed method can recommend a relatively reasonable standing position by only providing a landscape image in portrait landscape photography, which greatly increases the availability.

------------------------------------------------------------------------

35\. · 44% match · 2018 · 1.6 cit/yr\
**A Spring-Electric Graph Model for Socialized Group Photography** ([link](https://doi.org/10.1109/TMM.2017.2750420))\
Y. Rawat, Ming-Li Song, and Mohan Kankanhalli\
*IEEE Transactions on Multimedia* · Mar 1, 2018 · 14 citations

> Visual balance is considered as one of the important factors in defining the aesthetic quality of visual arts. In this paper, we propose a novel method to obtain visual balance in a layout with dynamic visual elements. We use the idea of a spring-electric graph model and augment it with the concept of color energy from the literature of visual arts. We also present an interesting application of the proposed model in photography assistance. We focus on group photography and utilize social media images along with the proposed spring-electric model for providing a recommendation to the user. The proposed method can provide real-time feedback to the user regarding the arrangement of people, their position, and relative size on the image frame. We conducted qualitative experiments along with user studies to evaluate the proposed method. Experimental results and user studies show the effectiveness of the proposed model in obtaining visual balance and group photography recommendation.

------------------------------------------------------------------------

36\. · 43% match · 2014 · 1.1 cit/yr\
**Finding your spot: A photography suggestion system for placing human in the scene** ([link](https://doi.org/10.1109/ICIP.2014.7025111))\
Shuang Ma, Yang-Yu Fan, and Chang Wen Chen\
*2014 IEEE International Conference on Image Processing (ICIP)* · Oct 1, 2014 · 13 citations

> Capturing a professional like photo is always a challenging task, especially for novice users. This paper proposes a photography suggestion approach to assist users to take high visual quality photos with human in the scene. In this research, we first investigate a set of aesthetic composition rules and visual perception principles to construct an aesthetic score prediction model in order to measure visual quality in terms of photo composition. Then we conduct a study on professional photos to define a proper size for the enclosure of human into the picture of a given scene. The proposed approach is able to leverage saliency and geometric detection to represent composition features. Finally, we utilize an efficient hierarchical search to obtain the optimal enclosure for human in the scene. Extensive experiments have been performed for hot spot landmark locations. Through subjective evaluation, the results show that the proposed approach can effectively provide appealing composition recommendation to help users take high quality photos with human in the scene.

------------------------------------------------------------------------

37\. · 42% match · 2012 · 5.1 cit/yr\
**OSCAR: On-Site Composition and Aesthetics Feedback Through Exemplars for Photographers** ([link](https://doi.org/10.1007/s11263-011-0478-3))\
Lei Yao, Poonam Suryanarayan, Mu Qiao, J. Z. Wang, and Jia Li\
*International Journal of Computer Vision* · Feb 1, 2012 · 76 citations

------------------------------------------------------------------------

38\. · 42% match · 2023\
**Virtual group photography based on scene and person perception** ([link](https://doi.org/10.1016/j.heliyon.2023.e23568))\
Zhenquan Shi et al.\
*Heliyon* · Dec 13, 2023 · 0 citations

> Group photos have become indispensable in various gathering scenarios, such as family reunions, friends’ gatherings, competitions, conferences, store openings, and school graduation ceremonies. The researchers tried automatically adding people who could not participate in the group photo. However, the current research on generating the pose or position of the person by context prediction of the group photo ignores the individual attributes (such as height and body shape) of the target person and does not consider the pose and boundary of the person at the same time. To address these issues, we propose a virtual group photography model that combines the global context of a group photo and the individual attributes of the target person. The model is divided into two stages. The first stage is to predict the person’s position, pose, and boundary in the new group photo based on the context of the input group photo and the person’s characteristics. The second stage generates new group photos based on the first stage’s pose and boundary results. The experimental results show that our method can significantly improve the harmony and authenticity of the synthesis of people in group photos and synthesize the characters that should exist in the group photo, which is very suitable for the field of group photos.

------------------------------------------------------------------------

39\. · 41% match · 2026\
**Vision-Language Models with In-Context Learning for In-Camera Portrait Composition Guidance** ([link](https://doi.org/10.1145/3830397.3841846))\
Duo-Tun Wang et al.\
*Adjunct Proceedings of the 39th Annual ACM Symposium on User Interface Software and Technology* · Nov 2, 2026 · 0 citations

> Capturing aesthetically pleasing portraits requires specialized compositional knowledge that ordinary users often lack, making it difficult for them to achieve optimal camera framing. While vision-language models (VLMs) excel at general image understanding, they frequently produce overly positive feedback and lack the granular structural awareness needed to generate actionable compositional guidance. To address this, we present a visual in-context learning (ICL) framework that equips VLMs with augmented aesthetic evaluation capabilities. By retrieving structurally similar, professionally reframed image-composition analyses as visual prompts, our framework grounds VLM’s reasoning in established aesthetic standards, e.g., the rule of thirds and leading lines, and enables mapping compositional flaws to specific camera instructions.

------------------------------------------------------------------------

40\. · 40% match · 2015 · 2.9 cit/yr\
**Context-Aware Photography Learning for Smart Mobile Devices** ([link](https://doi.org/10.1145/2808199))\
Y. Rawat and Mohan Kankanhalli\
*ACM Transactions on Multimedia Computing, Communications, and Applications (TOMM)* · Oct 21, 2015 · 32 citations

> In this work we have developed a photography model based on machine learning which can assist a user in capturing high quality photographs. As scene composition and camera parameters play a vital role in aesthetics of a captured image, the proposed method addresses the problem of learning photographic composition and camera parameters. Further, we observe that context is an important factor from a photography perspective, we therefore augment the learning with associated contextual information. The proposed method utilizes publicly available photographs along with social media cues and associated metainformation in photography learning. We define context features based on factors such as time, geolocation, environmental conditions and type of image, which have an impact on photography. We also propose the idea of computing the photographic composition basis, eigenrules and baserules , to support our composition learning. The proposed system can be used to provide feedback to the user regarding scene composition and camera parameters while the scene is being captured. It can also recommend position in the frame where people should stand for better composition. Moreover, it also provides camera motion guidance for pan, tilt and zoom to the user for improving scene composition.

------------------------------------------------------------------------

41\. · 39% match · 2025 · 4.5 cit/yr\
**Towards Smart Point-and-Shoot Photography** ([link](https://doi.org/10.1109/CVPR52734.2025.02630))\
Jia-Wang Li, Fei Zhou, Zhipeng Zhong, Jiong-Zhi Lin, and G. Qiu\
*2025 IEEE/CVF Conference on Computer Vision and Pattern Recognition (CVPR)* · May 6, 2025 · 7 citations

> Hundreds of millions of people routinely take photos using their smartphones as point and shoot (PAS) cameras, yet very few would have the photography skills to compose a good shot of a scene. While traditional PAS cameras have built-in functions to ensure a photo is well focused and has the right brightness, they cannot tell the users how to compose the best shot of a scene. In this paper, we present a first of its kind smart point and shoot (SPAS) system to help users to take good photos. Our SPAS proposes to help users to compose a good shot of a scene by automatically guiding the users to adjust the camera pose live on the scene. We first constructed a large dataset containing 320K images with camera pose information from 4000 scenes. We then developed an innovative CLIP-based Composition Quality Assessment (CCQA) model to assign pseudo labels to these images. The CCQA introduces a unique learnable text embedding technique to learn continuous word embeddings capable of discerning subtle visual quality differences in the range covered by five levels of quality description words {bad, poor, fair, good, perfect}. And finally we have developed a camera pose adjustment model (CPAM) which first determines if the current view can be further improved and if so it outputs the adjust suggestion in the form of two camera pose adjustment angles. The two tasks of CPAM make decisions in a sequential manner and each involves different sets of training samples, we have developed a mixture-of-experts model with a gated loss function to train the CPAM in an end-to-end manner. We will present extensive results to demonstrate the performances of our SPAS system using publicly available image composition datasets.

------------------------------------------------------------------------

42\. · 39% match · 2025\
**Interaction Techniques for Taking Selfies: A Review** ([link](https://doi.org/10.1080/10447318.2025.2513582))\
Shao-Wei Chu and Hua-Wei Tu\
*International Journal of Human–Computer Interaction* · Jun 13, 2025 · 0 citations

> Abstract In this work, we present an overview of current selfie techniques and state-of-the-art selfie systems that aim to simplify and enhance the experience of capturing excellent selfies. We contribute a comprehensive framework that summarizes the process of selfie interaction, categorizing the diverse techniques employed at each phase of the selfie-capturing procedure. Following our review of selfie techniques, we offer recommendations for the design of selfie cameras, interaction methods, and evaluation criteria for selfie interaction techniques. Our reviews on selfie-related technologies hold the potential to enrich human-computer interaction research in this domain and can serve as a valuable resource for informing marketing strategies for both hardware and software selfie applications.

------------------------------------------------------------------------

43\. · 38% match · 2025 · 14 cit/yr\
**PhotoFramer: Multi-modal Image Composition Instruction** ([link](https://doi.org/10.48550/arXiv.2512.00993))\
Zhi-Yuan You et al.\
*Computer Vision and Pattern Recognition* · Nov 30, 2025 · 14 citations

> Composition matters during the photo-taking process, yet many casual users struggle to frame well-composed images. To provide composition guidance, we introduce PhotoFramer, a multi-modal composition instruction framework. Given a poorly composed image, PhotoFramer first describes how to improve the composition in natural language and then generates a well-composed example image. To train such a model, we curate a large-scale dataset. Inspired by how humans take photos, we organize composition guidance into a hierarchy of sub-tasks: shift, zoom-in, and view-change tasks. Shift and zoom-in data are sampled from existing cropping datasets, while view-change data are obtained via a two-stage pipeline. First, we sample pairs with varying viewpoints from multi-view datasets, and train a degradation model to transform well-composed photos into poorly composed ones. Second, we apply this degradation model to expert-taken photos to synthesize poor images to form training pairs. Using this dataset, we finetune a model that jointly processes and generates both text and images, enabling actionable textual guidance with illustrative examples. Extensive experiments demonstrate that textual instructions effectively steer image composition, and coupling them with exemplars yields consistent improvements over exemplar-only baselines. PhotoFramer offers a practical step toward composition assistants that make expert photographic priors accessible to everyday users.

------------------------------------------------------------------------

44\. · 38% match · 2014 · 0.1 cit/yr\
**Taking good selfies on your phone** ([link](https://doi.org/10.1145/2647868.2654865))\
Mei-Chen Yeh and Hsiao-Wei Lin\
*Proceedings of the 22nd ACM international conference on Multimedia* · Nov 3, 2014 · 1 citations

> Selfies are in vogue because smartphones and social media websites have helped popularize the phenomenon whereby people can easily take and share self-portrait photographs. However, taking good selfies is not always a trivial task for end users. In this demonstration we present a tool for guiding users on which angles to take selfies from. Dissimilar to existing techniques that enhance the aesthetic quality of selfies through a post-processing procedure, the proposed approach focuses on the creation of a good look before the photo is captured. A few distinctive patterns automatically discovered from a collection of online profile pictures are used to score a selfie in angle. The technique should enable new features such as “virtual portraitist” for current consumer cameras and smartphones, providing an interactive approach for capturing selfies.

------------------------------------------------------------------------

45\. · 37% match · 2026\
**PoseMate: A Conceptual Framework for AI-Generated Socially Driven Pose Guidance for Gen Z Photo-Taking** ([link](https://doi.org/10.15187/adr.2026.05.39.2.77))\
Nur Izzatty Binti Mohamad Jamal and Bokyung Lee\
*Archives of Design Research* · May 31, 2026 · 0 citations

------------------------------------------------------------------------

46\. · 37% match · 2026 · 3.1 cit/yr\
**PortraitCraft: A Benchmark for Portrait Composition Understanding and Generation** ([link](https://doi.org/10.48550/arXiv.2604.03611))\
Yu-Yang Sha et al.\
*ArXiv* · Apr 4, 2026 · 2 citations

> Portrait composition plays a central role in portrait aesthetics and visual communication, yet existing datasets and benchmarks mainly focus on coarse aesthetic scoring, generic image aesthetics, or unconstrained portrait generation. This limits systematic research on structured portrait composition analysis and controllable portrait generation under explicit composition requirements. In this paper, we introduce PortraitCraft, a unified benchmark for portrait composition understanding and generation. PortraitCraft is built on a dataset of approximately 50,000 curated real portrait images with structured multi-level supervision, including global composition scores, annotations over 13 composition attributes, attribute-level explanation texts, visual question answering pairs, and composition-oriented textual descriptions for generation. Based on this dataset, we establish two complementary benchmark tasks for composition understanding and composition-aware generation within a unified framework. The first evaluates portrait composition understanding through score prediction, fine-grained attribute reasoning, and image-grounded visual question answering, while the second evaluates portrait generation from structured composition descriptions under explicit composition constraints. We further define standardized evaluation protocols and provide reference baseline results with representative multimodal models. PortraitCraft provides a comprehensive benchmark for future research on fine-grained portrait understanding, interpretable aesthetic assessment, and controllable portrait generation.

------------------------------------------------------------------------

47\. · 36% match · 2022 · 0.8 cit/yr\
**Optimal Composition Recommendation for Portrait Photography** ([link](https://doi.org/10.1145/3550082.3564206))\
Xue Song, Jia-Liang Pan, Fu-Zhang Wu, and Wei-Ming Dong\
*SIGGRAPH Asia 2022 Posters* · Dec 6, 2022 · 3 citations

------------------------------------------------------------------------

48\. · 35% match · 2013 · 1.1 cit/yr\
**Where should I stand? Learning based human position recommendation for mobile photographing** ([link](https://doi.org/10.1007/s11042-012-1343-2))\
Peng-Fei Xu, Hong-Xun Yao, R. Ji, Xian-Ming Liu, and Xiao-Shuai Sun\
*Multimedia Tools and Applications* · Jan 18, 2013 · 15 citations

------------------------------------------------------------------------

49\. · 34% match · 2022 · 0.2 cit/yr\
**Aesthetic Language Guidance Generation of Images Using Attribute Comparison** ([link](https://doi.org/10.48550/arXiv.2208.04740))\
Xin Jin et al.\
*ArXiv* · Aug 9, 2022 · 1 citations

> With the vigorous development of mobile photography technology, major mobile phone manufacturers are scrambling to improve the shooting ability of equipments and the photo beautification algorithm of software. However, the improvement of intelligent equipments and algorithms cannot replace human subjective photography technology. In this paper, we propose the aesthetic language guidance of image (ALG). We divide ALG into ALG-T and ALG-I according to whether the guiding rules are based on photography templates or guidance images. Whether it is ALG-T or ALG-I, we guide photography from three attributes of color, lighting and composition of the images. The differences of the three attributes between the input images and the photography templates or the guidance images are described in natural language, which is aesthetic natural language guidance (ALG). Also, because of the differences in lighting and composition between landscape images and portrait images, we divide the input images into landscape images and portrait images. Both ALG-T and ALG-I conduct aesthetic language guidance respectively for the two types of input images (landscape images and portrait images).

------------------------------------------------------------------------

50\. · 32% match · 2010 · 9.3 cit/yr\
**Learning to photograph** ([link](https://doi.org/10.1145/1873951.1873992))\
Bin Cheng, Bing-Bing Ni, S. Yan, and Q. Tian\
*Proceedings of the 18th ACM international conference on Multimedia* · Oct 25, 2010 · 150 citations

> In this paper, we propose an intelligent photography system, which automatically and professionally generates/recommends user-favorite photo(s) from a wide view or a continuous view sequence. This task is quite challenging given that the evaluation of photo quality is under-determined and usually subjective. Motivated by the recent prevalence of online media, we present a solution y mining the underlying knowledge and experience of the photographers from massively crawled professional photos (about 100,000 images, which are highly ranked by users) of those popular photo sharing websites, e.g. Flickr.com. Generally far contexts are critical in characterizing the composition rules for professional photos, and thus we present a method called omni-range context modeling to learn the patch/object spatial correlation distribution for the concurrent patch/object pair of arbitrary distance. The learned photo omni-range context priors then serve as rules to guide the composition of professional photos. When a wide view is fed into the system, these priors are utilized together with other cues (e.g., placements of faces at different poses, patch number, etc) to form a posterior probability formulation for professional sub-view finding. Moreover, this system can function as intelligent professionalview guider based on real-time view quality assessment and the embedded compass (for recording capture direction). Beyond the salient areas targeted by most existing view recommendation algorithms, the proposed system targets at professional photo composition. Qualitative experiments as well as comprehensive user studies well demonstrate the validity and efficiency of the proposed omnirange context learning method as well as the automatic view finding framework.

*Showing top 50 of 58 papers. Full details available via CSV or BibTeX export.*
