package com.ss.editor;

import java.util.ResourceBundle;

/** Localized UI labels, grouped by component. Java reads UTF-8 property bundles directly. */
public final class Messages {
    private Messages() {}

    private static final ResourceBundle BUNDLE = ResourceBundle.getBundle("messages.messages");

    public static final String EDITOR_MENU_FILE = BUNDLE.getString("EditorMenuFile");
    public static final String EDITOR_MENU_FILE_OPEN_ASSET = BUNDLE.getString("EditorMenuFileOpenAsset");
    public static final String EDITOR_MENU_FILE_OPEN_ASSET_DIRECTORY_CHOOSER = BUNDLE.getString("EditorMenuFileOpenAssetDirectoryChooser");
    public static final String EDITOR_MENU_FILE_REOPEN_ASSET_FOLDER = BUNDLE.getString("EditorMenuFileReopenAssetFolder");
    public static final String EDITOR_MENU_FILE_EXIT = BUNDLE.getString("EditorMenuFileExit");
    public static final String EDITOR_MENU_OTHER = BUNDLE.getString("EditorMenuOther");
    public static final String EDITOR_MENU_OTHER_SETTINGS = BUNDLE.getString("EditorMenuOtherSettings");
    public static final String EDITOR_MENU_HELP = BUNDLE.getString("EditorMenuHelp");
    public static final String EDITOR_MENU_HELP_ABOUT = BUNDLE.getString("EditorMenuHelpAbout");
    public static final String EDITOR_TOOL_ASSET = BUNDLE.getString("EditorToolAsset");

    public static final String ASSET_COMPONENT_RESOURCE_TREE_CONTEXT_MENU_NEW_FILE = BUNDLE.getString("AssetComponentResourceTreeContextMenuNewFile");
    public static final String ASSET_COMPONENT_RESOURCE_TREE_CONTEXT_MENU_OPEN_FILE = BUNDLE.getString("AssetComponentResourceTreeContextMenuOpenFile");
    public static final String ASSET_COMPONENT_RESOURCE_TREE_CONTEXT_MENU_OPEN_WITH_FILE = BUNDLE.getString("AssetComponentResourceTreeContextMenuOpenWithFile");
    public static final String ASSET_COMPONENT_RESOURCE_TREE_CONTEXT_MENU_COPY_FILE = BUNDLE.getString("AssetComponentResourceTreeContextMenuCopyFile");
    public static final String ASSET_COMPONENT_RESOURCE_TREE_CONTEXT_MENU_CUT_FILE = BUNDLE.getString("AssetComponentResourceTreeContextMenuCutFile");
    public static final String ASSET_COMPONENT_RESOURCE_TREE_CONTEXT_MENU_PASTE_FILE = BUNDLE.getString("AssetComponentResourceTreeContextMenuPasteFile");
    public static final String ASSET_COMPONENT_RESOURCE_TREE_CONTEXT_MENU_CONVERT_FILE = BUNDLE.getString("AssetComponentResourceTreeContextMenuConvertFile");
    public static final String ASSET_COMPONENT_RESOURCE_TREE_CONTEXT_MENU_OPEN_FILE_BY_EXTERNAL_EDITOR = BUNDLE.getString("AssetComponentResourceTreeContextMenuOpenFileByExternalEditor");
    public static final String ASSET_COMPONENT_RESOURCE_TREE_CONTEXT_MENU_RENAME_FILE = BUNDLE.getString("AssetComponentResourceTreeContextMenuRenameFile");

    public static final String FILE_EDITOR_ACTION_SAVE = BUNDLE.getString("FileEditorActionSave");

    public static final String SCENE_FILE_EDITOR_ACTION_SELECTION = BUNDLE.getString("SceneFileEditorActionSelection");
    public static final String SCENE_FILE_EDITOR_ACTION_GRID = BUNDLE.getString("SceneFileEditorActionGrid");
    public static final String SCENE_FILE_EDITOR_ACTION_STATISTICS = BUNDLE.getString("SceneFileEditorActionStatistics");
    public static final String SCENE_FILE_EDITOR_ACTION_MOVE_TOOL = BUNDLE.getString("SceneFileEditorActionMoveTool");
    public static final String SCENE_FILE_EDITOR_ACTION_SCALE_TOOL = BUNDLE.getString("SceneFileEditorActionScaleTool");
    public static final String SCENE_FILE_EDITOR_ACTION_ROTATION_TOOL = BUNDLE.getString("SceneFileEditorActionRotationTool");
    public static final String SCENE_FILE_EDITOR_ACTION_CAMERA_LIGHT = BUNDLE.getString("SceneFileEditorActionCameraLight");
    public static final String SCENE_FILE_EDITOR_ACTION_SHOW_LIGHTS = BUNDLE.getString("SceneFileEditorActionShowLights");
    public static final String SCENE_FILE_EDITOR_ACTION_SHOW_AUDIO = BUNDLE.getString("SceneFileEditorActionShowAudio");

    public static final String MATERIAL_FILE_EDITOR_ACTION_CUBE = BUNDLE.getString("MaterialFileEditorActionCube");
    public static final String MATERIAL_FILE_EDITOR_ACTION_SPHERE = BUNDLE.getString("MaterialFileEditorActionSphere");
    public static final String MATERIAL_FILE_EDITOR_ACTION_PLANE = BUNDLE.getString("MaterialFileEditorActionPlane");
    public static final String MATERIAL_FILE_EDITOR_ACTION_LIGHT = BUNDLE.getString("MaterialFileEditorActionLight");

    public static final String ASSET_EDITOR_DIALOG_TITLE = BUNDLE.getString("AssetEditorDialogTitle");
    public static final String ASSET_EDITOR_DIALOG_BUTTON_OK = BUNDLE.getString("AssetEditorDialogButtonOk");
    public static final String ASSET_EDITOR_DIALOG_BUTTON_CANCEL = BUNDLE.getString("AssetEditorDialogButtonCancel");

    public static final String PARTICLE_ASSET_EDITOR_DIALOG_TEXTURE_PARAM_LABEL = BUNDLE.getString("ParticlesAssetEditorDialogTextureParamLabel");
    public static final String PARTICLE_ASSET_EDITOR_DIALOG_LIGHTING_TRANSFORM_LABEL = BUNDLE.getString("ParticlesAssetEditorDialogTextureLightingTransformLabel");

    public static final String MATERIAL_FILE_EDITOR_TEXTURES_COMPONENT_TITLE = BUNDLE.getString("MaterialFileEditorTexturesComponentTitle");
    public static final String MATERIAL_FILE_EDITOR_COLORS_COMPONENT_TITLE = BUNDLE.getString("MaterialFileEditorColorsComponentTitle");
    public static final String MATERIAL_FILE_EDITOR_OTHER_COMPONENT_TITLE = BUNDLE.getString("MaterialFileEditorOtherComponentTitle");
    public static final String MATERIAL_FILE_EDITOR_RENDER_PARAMS_COMPONENT_TITLE = BUNDLE.getString("MaterialFileEditorRenderParamsComponentTitle");

    public static final String TEXTURE_2D_MATERIAL_PARAM_CONTROL_REPEAT = BUNDLE.getString("Texture2DMaterialParamControlRepeat");
    public static final String TEXTURE_2D_MATERIAL_PARAM_CONTROL_FLIP = BUNDLE.getString("Texture2DMaterialParamControlFlip");
    public static final String TEXTURE_2D_MATERIAL_PARAM_CONTROL_ADD = BUNDLE.getString("Texture2DMaterialParamControlAdd");
    public static final String TEXTURE_2D_MATERIAL_PARAM_CONTROL_REMOVE = BUNDLE.getString("Texture2DMaterialParamControlRemove");

    public static final String COLOR_MATERIAL_PARAM_CONTROL_REMOVE = BUNDLE.getString("ColorMaterialParamControlRemove");

    public static final String MATERIAL_RENDER_STATE_FACE_CULL_MODE = BUNDLE.getString("MaterialRenderStateFaceCullMode");
    public static final String MATERIAL_RENDER_STATE_BLEND_MODE = BUNDLE.getString("MaterialRenderStateBlendMode");
    public static final String MATERIAL_RENDER_STATE_POLY_OFFSET_FACTOR = BUNDLE.getString("MaterialRenderStatePolyOffsetFactor");
    public static final String MATERIAL_RENDER_STATE_POLY_OFFSET_UNITS = BUNDLE.getString("MaterialRenderStatePolyOffsetUnits");
    public static final String MATERIAL_RENDER_STATE_POINT_SPRITE = BUNDLE.getString("MaterialRenderStatePointSprite");
    public static final String MATERIAL_RENDER_STATE_DEPTH_WRITE = BUNDLE.getString("MaterialRenderStateDepthWrite");
    public static final String MATERIAL_RENDER_STATE_COLOR_WRITE = BUNDLE.getString("MaterialRenderStateColorWrite");
    public static final String MATERIAL_RENDER_STATE_DEPTH_TEST = BUNDLE.getString("MaterialRenderStateDepthTest");
    public static final String MATERIAL_RENDER_STATE_WIREFRAME = BUNDLE.getString("MaterialRenderStateWireframe");
    public static final String MATERIAL_EDITOR_MATERIAL_TYPE_LABEL = BUNDLE.getString("MaterialFileEditorMaterialTypeLabel");
    public static final String MATERIAL_FILE_EDITOR_BUCKET_TYPE_LABEL = BUNDLE.getString("MaterialFileEditorBucketTypeLabel");

    public static final String TEXT_FILE_EDITOR_NAME = BUNDLE.getString("TextFileEditorName");

    public static final String MATERIAL_EDITOR_NAME = BUNDLE.getString("MaterialFileEditorName");

    public static final String FILE_CREATOR_BUTTON_OK = BUNDLE.getString("FileCreatorButtonOk");
    public static final String FILE_CREATOR_FILE_NAME_LABEL = BUNDLE.getString("FileCreatorFileNameLabel");

    public static final String MATERIAL_FILE_CREATOR_TITLE = BUNDLE.getString("MaterialFileCreatorTitle");
    public static final String MATERIAL_FILE_CREATOR_MATERIAL_TYPE_LABEL = BUNDLE.getString("MaterialFileCreatorMaterialTypeLabel");
    public static final String MATERIAL_FILE_CREATOR_FILE_DESCRIPTION = BUNDLE.getString("MaterialFileCreatorFileDescription");
    public static final String MATERIAL_DEFINITION_FILE_CREATOR_FILE_DESCRIPTION = BUNDLE.getString("MaterialDefinitionFileCreatorFileDescription");
    public static final String MATERIAL_DEFINITION_FILE_CREATOR_TITLE = BUNDLE.getString("MaterialDefinitionFileCreatorTitle");
    public static final String MATERIAL_DEFINITION_FILE_CREATOR_GLSL_LABEL = BUNDLE.getString("MaterialDefinitionFileCreatorGlslLabel");

    public static final String SINGLE_COLOR_TEXTURE_FILE_CREATOR_TITLE = BUNDLE.getString("SingleColorTextureFileCreatorTitle");
    public static final String SINGLE_COLOR_TEXTURE_FILE_CREATOR_WIDTH = BUNDLE.getString("SingleColorTextureFileCreatorWidth");
    public static final String SINGLE_COLOR_TEXTURE_FILE_CREATOR_HEIGHT = BUNDLE.getString("SingleColorTextureFileCreatorHeight");
    public static final String SINGLE_COLOR_TEXTURE_FILE_CREATOR_COLOR = BUNDLE.getString("SingleColorTextureFileCreatorColor");
    public static final String SINGLE_COLOR_TEXTURE_FILE_CREATOR_DESCRIPTION = BUNDLE.getString("SingleColorTextureFileCreatorDescription");

    public static final String SETTINGS_DIALOG_TITLE = BUNDLE.getString("SettingsDialogTitle");
    public static final String SETTINGS_DIALOG_FXAA = BUNDLE.getString("SettingsDialogFXAA");
    public static final String SETTINGS_DIALOG_STOP_RENDER_ON_LOST_FOCUS = BUNDLE.getString("SettingsDialogStopRenderOnLostFocus");
    public static final String SETTINGS_DIALOG_FRAME_RATE = BUNDLE.getString("SettingsDialogFrameRate");
    public static final String SETTINGS_DIALOG_GAMMA_CORRECTION = BUNDLE.getString("SettingsDialogGammaCorrection");
    public static final String SETTINGS_DIALOG_TONEMAP_FILTER = BUNDLE.getString("SettingsDialogToneMapFilter");
    public static final String SETTINGS_DIALOG_TONEMAP_FILTER_WHITE_POINT = BUNDLE.getString("SettingsDialogToneMapFilterWhitePoint");
    public static final String SETTINGS_DIALOG_ANISOTROPY = BUNDLE.getString("SettingsDialogAnisotropy");
    public static final String SETTINGS_DIALOG_BUTTON_OK = BUNDLE.getString("SettingsDialogButtonOk");
    public static final String SETTINGS_DIALOG_BUTTON_CANCEL = BUNDLE.getString("SettingsDialogButtonCancel");
    public static final String SETTINGS_DIALOG_MESSAGE = BUNDLE.getString("SettingsDialogMessage");
    public static final String SETTINGS_DIALOG_CAMERA_ANGLE = BUNDLE.getString("SettingsDialogCameraAngle");
    public static final String SETTINGS_DIALOG_AUTO_TANGENT_GENERATING = BUNDLE.getString("SettingsDialogAutoTangentGenerating");
    public static final String SETTINGS_DIALOG_DEFAULT_FLIPPED_TEXTURE = BUNDLE.getString("SettingsDialogUseFlipTexture");
    public static final String SETTINGS_DIALOG_DEFAULT_EDITOR_CAMERA_LAMP_ENABLED = BUNDLE.getString("SettingsDialogEditorCameraLampEnabled");
    public static final String SETTINGS_DIALOG_TAB_GRAPHICS = BUNDLE.getString("SettingsDialogTabGraphics");
    public static final String SETTINGS_DIALOG_TAB_OTHER = BUNDLE.getString("SettingsDialogTabOther");
    public static final String SETTINGS_DIALOG_CLASSPATH_FOLDER_LABEL = BUNDLE.getString("SettingsDialogClasspathFolderLabel");
    public static final String SETTINGS_DIALOG_THEME_LABEL = BUNDLE.getString("SettingsDialogThemeLabel");
    public static final String SETTINGS_DIALOG_OPEN_GL_LABEL = BUNDLE.getString("SettingsDialogOpenGLLabel");
    public static final String SETTINGS_DIALOG_CLASSPATH_FOLDER_CHOOSER_TITLE = BUNDLE.getString("SettingsDialogClasspathFolderChooserTitle");
    public static final String SETTINGS_DIALOG_ENVS_FOLDER_LABEL = BUNDLE.getString("SettingsDialogEnvsFolderLabel");
    public static final String SETTINGS_DIALOG_ENVS_FOLDER_CHOOSER_TITLE = BUNDLE.getString("SettingsDialogEnvsFolderChooserTitle");

    public static final String BLEND_TO_J3O_FILE_CONVERTER_DESCRIPTION = BUNDLE.getString("BlendToJ3oFileConverterDescription");

    public static final String FBX_TO_J3O_FILE_CONVERTER_DESCRIPTION = BUNDLE.getString("FBXToJ3oFileConverterDescription");

    public static final String OBJ_TO_J3O_FILE_CONVERTER_DESCRIPTION = BUNDLE.getString("ObjToJ3oFileConverterDescription");

    public static final String SCENE_TO_J3O_FILE_CONVERTER_DESCRIPTION = BUNDLE.getString("SceneToJ3oFileConverterDescription");

    public static final String MESH_XML_TO_J3O_FILE_CONVERTER_DESCRIPTION = BUNDLE.getString("MeshXmlToJ3oFileConverterDescription");

    public static final String MODEL_FILE_EDITOR_NAME = BUNDLE.getString("ModelFileEditorName");
    public static final String MODEL_FILE_EDITOR_NO_SKY = BUNDLE.getString("ModelFileEditorNoSky");
    public static final String MODEL_FILE_EDITOR_FAST_SKY = BUNDLE.getString("ModelFileEditorFastSky");
    public static final String MODEL_FILE_EDITOR_NODE_MESH = BUNDLE.getString("ModelFileEditorNodeMesh");
    public static final String MODEL_FILE_EDITOR_NODE_AMBIENT_LIGHT = BUNDLE.getString("ModelFileEditorNodeAmbientLight");
    public static final String MODEL_FILE_EDITOR_NODE_DIRECTION_LIGHT = BUNDLE.getString("ModelFileEditorNodeDirectionLight");
    public static final String MODEL_FILE_EDITOR_NODE_POINT_LIGHT = BUNDLE.getString("ModelFileEditorNodePointLight");
    public static final String MODEL_FILE_EDITOR_NODE_SPOT_LIGHT = BUNDLE.getString("ModelFileEditorNodeSpotLight");
    public static final String MODEL_FILE_EDITOR_NODE_LIGHT_PROBE = BUNDLE.getString("ModelFileEditorNodeLightProbe");
    public static final String MODEL_FILE_EDITOR_NODE_ANIM_CONTROL = BUNDLE.getString("ModelFileEditorNodeAnimControl");
    public static final String MODEL_FILE_EDITOR_NODE_PARTICLE_EMITTER_INFLUENCERS = BUNDLE.getString("ModelFileEditorNodeParticleEmitterInfluencers");
    public static final String MODEL_FILE_EDITOR_NODE_PARTICLE_EMITTER_INFLUENCER_EMPTY = BUNDLE.getString("ModelFileEditorNodeParticleEmitterInfluencerEmpty");
    public static final String MODEL_FILE_EDITOR_NODE_PARTICLE_EMITTER_INFLUENCER_DEFAULT = BUNDLE.getString("ModelFileEditorNodeParticleEmitterInfluencerDefault");
    public static final String MODEL_FILE_EDITOR_NODE_PARTICLE_EMITTER_INFLUENCER_RADIAL = BUNDLE.getString("ModelFileEditorNodeParticleEmitterInfluencerRadial");
    public static final String MODEL_FILE_EDITOR_NODE_PARTICLE_EMITTER_SHAPE_BOX = BUNDLE.getString("ModelFileEditorNodeParticleEmitterShapeBox");
    public static final String MODEL_FILE_EDITOR_NODE_PARTICLE_EMITTER_SHAPE_SPHERE = BUNDLE.getString("ModelFileEditorNodeParticleEmitterShapeSphere");
    public static final String MODEL_FILE_EDITOR_NODE_PARTICLE_EMITTER_SHAPE_POINT = BUNDLE.getString("ModelFileEditorNodeParticleEmitterShapePoint");
    public static final String MODEL_FILE_EDITOR_NODE_PARTICLE_EMITTER_SHAPE_MESH_VERTEX = BUNDLE.getString("ModelFileEditorNodeParticleEmitterShapeMeshVertex");
    public static final String MODEL_FILE_EDITOR_NODE_PARTICLE_EMITTER_SHAPE_MESH_FACE = BUNDLE.getString("ModelFileEditorNodeParticleEmitterShapeMeshFace");
    public static final String MODEL_FILE_EDITOR_NODE_PARTICLE_EMITTER_SHAPE_MESH_CONVEX_HULL = BUNDLE.getString("ModelFileEditorNodeParticleEmitterShapeMeshConvexHull");
    public static final String MODEL_FILE_EDITOR_NODE_STATIC_RIGID_BODY_CONTROL = BUNDLE.getString("ModelFileEditorNodeStaticRigidBodyControl");
    public static final String MODEL_FILE_EDITOR_NODE_RIGID_BODY_CONTROL = BUNDLE.getString("ModelFileEditorNodeRigidBodyControl");
    public static final String MODEL_FILE_EDITOR_NODE_CHARACTER_CONTROL = BUNDLE.getString("ModelFileEditorNodeCharacterControl");
    public static final String MODEL_FILE_EDITOR_NODE_SKELETON_CONTROL = BUNDLE.getString("ModelFileEditorNodeSkeletonControl");
    public static final String MODEL_FILE_EDITOR_NODE_VEHICLE_CONTROL = BUNDLE.getString("ModelFileEditorNodeVehicleControl");
    public static final String MODEL_FILE_EDITOR_NODE_RAGDOLL_CONTROL = BUNDLE.getString("ModelFileEditorNodeRagDollControl");
    public static final String MODEL_FILE_EDITOR_NODE_BOX_COLLISION_SHAPE = BUNDLE.getString("ModelFileEditorNodeBoxCollisionShape");
    public static final String MODEL_FILE_EDITOR_NODE_CAPSULE_COLLISION_SHAPE = BUNDLE.getString("ModelFileEditorNodeCapsuleCollisionShape");
    public static final String MODEL_FILE_EDITOR_NODE_CHILD_COLLISION_SHAPE = BUNDLE.getString("ModelFileEditorNodeChildCollisionShape");
    public static final String MODEL_FILE_EDITOR_NODE_COMPUTED_COLLISION_SHAPE = BUNDLE.getString("ModelFileEditorNodeComputedCollisionShape");
    public static final String MODEL_FILE_EDITOR_NODE_CONE_COLLISION_SHAPE = BUNDLE.getString("ModelFileEditorNodeConeCollisionShape");
    public static final String MODEL_FILE_EDITOR_NODE_CYLINDER_COLLISION_SHAPE = BUNDLE.getString("ModelFileEditorNodeCylinderCollisionShape");
    public static final String MODEL_FILE_EDITOR_NODE_GIMPACT_COLLISION_SHAPE = BUNDLE.getString("ModelFileEditorNodeGImpactCollisionShape");
    public static final String MODEL_FILE_EDITOR_NODE_HEIGHT_FIELD_COLLISION_SHAPE = BUNDLE.getString("ModelFileEditorNodeHeightFieldCollisionShape");
    public static final String MODEL_FILE_EDITOR_NODE_HULL_COLLISION_SHAPE = BUNDLE.getString("ModelFileEditorNodeHullCollisionShape");
    public static final String MODEL_FILE_EDITOR_NODE_MESH_COLLISION_SHAPE = BUNDLE.getString("ModelFileEditorNodeMeshCollisionShape");
    public static final String MODEL_FILE_EDITOR_NODE_PLANE_COLLISION_SHAPE = BUNDLE.getString("ModelFileEditorNodePlaneCollisionShape");
    public static final String MODEL_FILE_EDITOR_NODE_SPHERE_COLLISION_SHAPE = BUNDLE.getString("ModelFileEditorNodeSphereCollisionShape");
    public static final String MODEL_FILE_EDITOR_NODE_WHEEL = BUNDLE.getString("ModelFileEditorNodeWheel");
    public static final String MODEL_FILE_EDITOR_NODE_MOTION_CONTROL = BUNDLE.getString("ModelFileEditorNodeMotionControl");
    public static final String MODEL_FILE_EDITOR_NODE_MOTION_PATH = BUNDLE.getString("ModelFileEditorNodeMotionPath");
    public static final String MODEL_FILE_EDITOR_NODE_WAY_POINT = BUNDLE.getString("ModelFileEditorNodeWayPoint");
    public static final String MODEL_FILE_EDITOR_NODE_VERTEX_BUFFER = BUNDLE.getString("ModelFileEditorNodeVertexBuffer");

    public static final String SCENE_FILE_EDITOR_NAME = BUNDLE.getString("SceneFileEditorName");
    public static final String SCENE_FILE_EDITOR_TOOL_OBJECTS = BUNDLE.getString("SceneFileEditorToolObjects");
    public static final String SCENE_FILE_EDITOR_TOOL_EDITING = BUNDLE.getString("SceneFileEditorToolEditing");
    public static final String SCENE_FILE_EDITOR_TOOL_SCRIPTING = BUNDLE.getString("SceneFileEditorToolScripting");
    public static final String SCENE_FILE_EDITOR_TOOL_APP_STATES = BUNDLE.getString("SceneFileEditorToolAppStates");
    public static final String SCENE_FILE_EDITOR_TOOL_FILTERS = BUNDLE.getString("SceneFileEditorToolFilters");
    public static final String SCENE_FILE_EDITOR_TOOL_LAYERS = BUNDLE.getString("SceneFileEditorToolLayers");

    public static final String MODEL_NODE_TREE_ACTION_REMOVE = BUNDLE.getString("ModelNodeTreeActionRemove");
    public static final String MODEL_NODE_TREE_ACTION_RENAME = BUNDLE.getString("ModelNodeTreeActionRename");
    public static final String MODEL_NODE_TREE_ACTION_OPTIMIZE_GEOMETRY = BUNDLE.getString("ModelNodeTreeActionOptimizeGeometry");
    public static final String MODEL_NODE_TREE_ACTION_TOOLS = BUNDLE.getString("ModelNodeTreeActionTools");
    public static final String MODEL_NODE_TREE_ACTION_CREATE = BUNDLE.getString("ModelNodeTreeActionCreate");
    public static final String MODEL_NODE_TREE_ACTION_CREATE_NODE = BUNDLE.getString("ModelNodeTreeActionCreateNode");
    public static final String MODEL_NODE_TREE_ACTION_CREATE_SKY = BUNDLE.getString("ModelNodeTreeActionCreateSky");
    public static final String MODEL_NODE_TREE_ACTION_CREATE_PRIMITIVE = BUNDLE.getString("ModelNodeTreeActionCreatePrimitive");
    public static final String MODEL_NODE_TREE_ACTION_CREATE_PRIMITIVE_BOX = BUNDLE.getString("ModelNodeTreeActionCreatePrimitiveBox");
    public static final String MODEL_NODE_TREE_ACTION_CREATE_PRIMITIVE_SPHERE = BUNDLE.getString("ModelNodeTreeActionCreatePrimitiveSphere");
    public static final String MODEL_NODE_TREE_ACTION_CREATE_PRIMITIVE_QUAD = BUNDLE.getString("ModelNodeTreeActionCreatePrimitiveQuad");
    public static final String MODEL_NODE_TREE_ACTION_LOAD_MODEL = BUNDLE.getString("ModelNodeTreeActionLoadModel");
    public static final String MODEL_NODE_TREE_ACTION_LINK_MODEL = BUNDLE.getString("ModelNodeTreeActionLinkModel");
    public static final String MODEL_NODE_TREE_ACTION_TANGENT_GENERATOR = BUNDLE.getString("ModelNodeTreeActionTangentGenerator");
    public static final String MODEL_NODE_TREE_ACTION_LOD_GENERATOR = BUNDLE.getString("ModelNodeTreeActionLoDGenerator");
    public static final String MODEL_NODE_TREE_ACTION_LIGHT = BUNDLE.getString("ModelNodeTreeActionLight");
    public static final String MODEL_NODE_TREE_ACTION_AMBIENT_LIGHT = BUNDLE.getString("ModelNodeTreeActionAmbientLight");
    public static final String MODEL_NODE_TREE_ACTION_DIRECTION_LIGHT = BUNDLE.getString("ModelNodeTreeActionDirectionLight");
    public static final String MODEL_NODE_TREE_ACTION_POINT_LIGHT = BUNDLE.getString("ModelNodeTreeActionPointLight");
    public static final String MODEL_NODE_TREE_ACTION_SPOT_LIGHT = BUNDLE.getString("ModelNodeTreeActionSpotLight");
    public static final String MODEL_NODE_TREE_ACTION_ANIMATION_PLAY = BUNDLE.getString("ModelNodeTreeActionAnimationPlay");
    public static final String MODEL_NODE_TREE_ACTION_ANIMATION_PLAY_SETTINGS = BUNDLE.getString("ModelNodeTreeActionAnimationPlaySettings");
    public static final String MODEL_NODE_TREE_ACTION_ANIMATION_STOP = BUNDLE.getString("ModelNodeTreeActionAnimationStop");
    public static final String MODEL_NODE_TREE_ACTION_ANIMATION_MANUAL_EXTRAXT_SUB_ANIMATION = BUNDLE.getString("ModelNodeTreeActionAnimationManualExtractSubAnimation");
    public static final String MODEL_NODE_TREE_ACTION_CREATE_AUDIO_NODE = BUNDLE.getString("ModelNodeTreeActionCreateAudioNode");
    public static final String MODEL_NODE_TREE_ACTION_AUDIO_PLAY = BUNDLE.getString("ModelNodeTreeActionAudioPlay");
    public static final String MODEL_NODE_TREE_ACTION_AUDIO_STOP = BUNDLE.getString("ModelNodeTreeActionAudioStop");
    public static final String MODEL_NODE_TREE_ACTION_CREATE_TONEG0D_PARTICLE_EMITTER = BUNDLE.getString("ModelNodeTreeActionCreateToneg0dParticleEmitter");
    public static final String MODEL_NODE_TREE_ACTION_CREATE_SOFT_TONEG0D_PARTICLE_EMITTER = BUNDLE.getString("ModelNodeTreeActionCreateSoftToneg0dParticleEmitter");
    public static final String MODEL_NODE_TREE_ACTION_CREATE_DEFAULT_PARTICLE_EMITTER = BUNDLE.getString("ModelNodeTreeActionCreateDefaultParticleEmitter");
    public static final String MODEL_NODE_TREE_ACTION_RESET_PARTICLE_EMITTERS = BUNDLE.getString("ModelNodeTreeActionResetParticleEmitters");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_CHANGE_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterChangeShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_TRIANGLE_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterTriangleShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_BOX_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterBoxShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_POINT_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterPointShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_CYLINDER_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterCylinderShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_DOME_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterDomeShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_QUAD_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterQuadShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_SPHERE_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterSphereShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_MESH_VERTEX_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterMeshVertexShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_MESH_FACE_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterMeshFaceShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_MESH_CONVEX_HULL_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterMeshConvexHullShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_CHANGE_INFLUENCER = BUNDLE.getString("ModelNodeTreeActionParticleEmitterChangeInfluencer");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_INFLUENCER_DEFAULT = BUNDLE.getString("ModelNodeTreeActionParticleEmitterInfluencerDefault");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_INFLUENCER_EMPTY = BUNDLE.getString("ModelNodeTreeActionParticleEmitterInfluencerEmpty");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_INFLUENCER_RADIAL = BUNDLE.getString("ModelNodeTreeActionParticleEmitterInfluencerRadial");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_TORUS_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterTorusShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_MODEL_SHAPE = BUNDLE.getString("ModelNodeTreeActionParticleEmitterModelShape");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_CHANGE_PARTICLES_MESH = BUNDLE.getString("ModelNodeTreeActionParticleEmitterChangeParticlesMesh");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_PARTICLES_MESH_QUAD = BUNDLE.getString("ModelNodeTreeActionParticleEmitterParticlesMeshQuad");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_PARTICLES_MESH_POINT = BUNDLE.getString("ModelNodeTreeActionParticleEmitterParticlesMeshPoint");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_PARTICLES_MESH_IMPOSTOR = BUNDLE.getString("ModelNodeTreeActionParticleEmitterParticlesMeshImpostor");
    public static final String MODEL_NODE_TREE_ACTION_PARTICLE_EMITTER_PARTICLES_MESH_MODEL = BUNDLE.getString("ModelNodeTreeActionParticleEmitterParticlesMeshModel");
    public static final String MODEL_NODE_TREE_ACTION_CREATE_LAYER = BUNDLE.getString("ModelNodeTreeActionCreateLayer");
    public static final String MODEL_NODE_TREE_ACTION_ADD_USER_DATA = BUNDLE.getString("ModelNodeTreeActionAddUserData");
    public static final String MODEL_NODE_TREE_ACTION_ADD_CONTROL = BUNDLE.getString("ModelNodeTreeActionAddControl");
    public static final String MODEL_NODE_TREE_ACTION_ADD_CONTROL_RIGID_BODY = BUNDLE.getString("ModelNodeTreeActionAddControlRigidBody");
    public static final String MODEL_NODE_TREE_ACTION_ADD_CONTROL_STATIC_RIGID_BODY = BUNDLE.getString("ModelNodeTreeActionAddControlStaticRigidBody");
    public static final String MODEL_NODE_TREE_ACTION_ADD_CONTROL_NOTION = BUNDLE.getString("ModelNodeTreeActionAddControlMotion");
    public static final String MODEL_NODE_TREE_ACTION_ADD_CONTROL_CHARACTER = BUNDLE.getString("ModelNodeTreeActionAddControlCharacter");
    public static final String MODEL_NODE_TREE_ACTION_ADD_CONTROL_CUSTOM = BUNDLE.getString("ModelNodeTreeActionAddControlCustom");
    public static final String MODEL_NODE_TREE_ACTION_ADD_CONTROL_VEHICLE = BUNDLE.getString("ModelNodeTreeActionAddControlVehicle");
    public static final String MODEL_NODE_TREE_ACTION_ADD_CONTROL_KINEMATIC_RAGDOLL = BUNDLE.getString("ModelNodeTreeActionAddControlKinematicRagdoll");
    public static final String MODEL_NODE_TREE_ACTION_REACTIVATE = BUNDLE.getString("ModelNodeTreeActionReactivate");
    public static final String MODEL_NODE_TREE_ACTION_CHANGE_COLLISION_SHAPE = BUNDLE.getString("ModelNodeTreeActionChangeCollisionShape");
    public static final String MODEL_NODE_TREE_ACTION_GENERATE_COLLISION_SHAPE = BUNDLE.getString("ModelNodeTreeActionGenerateCollisionShape");
    public static final String MODEL_NODE_TREE_ACTION_BOX_COLLISION_SHAPE = BUNDLE.getString("ModelNodeTreeActionBoxCollisionShape");
    public static final String MODEL_NODE_TREE_ACTION_CAPSULE_COLLISION_SHAPE = BUNDLE.getString("ModelNodeTreeActionCapsuleCollisionShape");
    public static final String MODEL_NODE_TREE_ACTION_CONE_COLLISION_SHAPE = BUNDLE.getString("ModelNodeTreeActionConeCollisionShape");
    public static final String MODEL_NODE_TREE_ACTION_CYLINDER_COLLISION_SHAPE = BUNDLE.getString("ModelNodeTreeActionCylinderCollisionShape");
    public static final String MODEL_NODE_TREE_ACTION_SPHERE_COLLISION_SHAPE = BUNDLE.getString("ModelNodeTreeActionSphereCollisionShape");
    public static final String MODEL_NODE_TREE_ACTION_ADD_WHEEL = BUNDLE.getString("ModelNodeTreeActionAddWheel");
    public static final String MODEL_NODE_TREE_ACTION_ADD_TERRAIN = BUNDLE.getString("ModelNodeTreeActionAddTerrain");
    public static final String MODEL_PROPERTY_CULL_HINT = BUNDLE.getString("ModelPropertyCullHint");
    public static final String MODEL_PROPERTY_SHADOW_MODE = BUNDLE.getString("ModelPropertyShadowMode");
    public static final String MODEL_PROPERTY_QUEUE_BUCKET = BUNDLE.getString("ModelPropertyQueueBucket");
    public static final String MODEL_PROPERTY_LOCATION = BUNDLE.getString("ModelPropertyLocation");
    public static final String MODEL_PROPERTY_SCALE = BUNDLE.getString("ModelPropertyScale");
    public static final String MODEL_PROPERTY_ROTATION = BUNDLE.getString("ModelPropertyRotation");
    public static final String MODEL_PROPERTY_MATERIAL = BUNDLE.getString("ModelPropertyMaterial");
    public static final String MODEL_PROPERTY_DIRECTION = BUNDLE.getString("ModelPropertyDirection");
    public static final String MODEL_PROPERTY_RADIUS = BUNDLE.getString("ModelPropertyRadius");
    public static final String MODEL_PROPERTY_COLOR = BUNDLE.getString("ModelPropertyColor");
    public static final String MODEL_PROPERTY_INNER_ANGLE = BUNDLE.getString("ModelPropertyInnerAngle");
    public static final String MODEL_PROPERTY_OUTER_ANGLE = BUNDLE.getString("ModelPropertyOuterAngle");
    public static final String MODEL_PROPERTY_MIN = BUNDLE.getString("ModelPropertyMin");
    public static final String MODEL_PROPERTY_MAX = BUNDLE.getString("ModelPropertyMax");
    public static final String MODEL_PROPERTY_IS_LOOPING = BUNDLE.getString("ModelPropertyIsLooping");
    public static final String MODEL_PROPERTY_IS_REVERB = BUNDLE.getString("ModelPropertyIsReverb");
    public static final String MODEL_PROPERTY_IS_DIRECTIONAL = BUNDLE.getString("ModelPropertyIsDirectional");
    public static final String MODEL_PROPERTY_IS_POSITIONAL = BUNDLE.getString("ModelPropertyIsPositional");
    public static final String MODEL_PROPERTY_AUDIO_PITCH = BUNDLE.getString("ModelPropertyAudioPitch");
    public static final String MODEL_PROPERTY_AUDIO_VOLUME = BUNDLE.getString("ModelPropertyAudioVolume");
    public static final String MODEL_PROPERTY_TIME_OFFSET = BUNDLE.getString("ModelPropertyTimeOffset");
    public static final String MODEL_PROPERTY_MAX_DISTANCE = BUNDLE.getString("ModelPropertyMaxDistance");
    public static final String MODEL_PROPERTY_REF_DISTANCE = BUNDLE.getString("ModelPropertyRefDistance");
    public static final String MODEL_PROPERTY_AUDIO_DATA = BUNDLE.getString("ModelPropertyAudioData");
    public static final String MODEL_PROPERTY_VELOCITY = BUNDLE.getString("ModelPropertyVelocity");
    public static final String MODEL_PROPERTY_LOD = BUNDLE.getString("ModelPropertyLoD");
    public static final String MODEL_PROPERTY_TRIANGLE_COUNT = BUNDLE.getString("ModelPropertyTriangleCount");
    public static final String MODEL_PROPERTY_LEVEL = BUNDLE.getString("ModelPropertyLevel");
    public static final String MODEL_PROPERTY_LAYER = BUNDLE.getString("ModelPropertyLayer");
    public static final String MODEL_PROPERTY_VALUE = BUNDLE.getString("ModelPropertyValue");
    public static final String MODEL_PROPERTY_ID = BUNDLE.getString("ModelPropertyId");
    public static final String MODEL_PROPERTY_INSTANCE_COUNT = BUNDLE.getString("ModelPropertyInstanceCount");
    public static final String MODEL_PROPERTY_VERTEX_COUNT = BUNDLE.getString("ModelPropertyVertexCount");
    public static final String MODEL_PROPERTY_NUM_LOD_LEVELS = BUNDLE.getString("ModelPropertyNumLodLevels");
    public static final String MODEL_PROPERTY_MODE = BUNDLE.getString("ModelPropertyMode");
    public static final String MODEL_PROPERTY_TYPE = BUNDLE.getString("ModelPropertyType");
    public static final String MODEL_PROPERTY_FORMAT = BUNDLE.getString("ModelPropertyFormat");
    public static final String MODEL_PROPERTY_USAGE = BUNDLE.getString("ModelPropertyUsage");
    public static final String MODEL_PROPERTY_UNIQ_ID = BUNDLE.getString("ModelPropertyUniqId");
    public static final String MODEL_PROPERTY_BASE_INSTANCE_COUNT = BUNDLE.getString("ModelPropertyBaseInstanceCount");
    public static final String MODEL_PROPERTY_INSTANCE_SPAN = BUNDLE.getString("ModelPropertyInstanceSpan");
    public static final String MODEL_PROPERTY_NUM_COMPONENTS = BUNDLE.getString("ModelPropertyNumComponents");
    public static final String MODEL_PROPERTY_NUM_ELEMENTS = BUNDLE.getString("ModelPropertyNumElements");
    public static final String MODEL_PROPERTY_OFFSET = BUNDLE.getString("ModelPropertyOffset");
    public static final String MODEL_PROPERTY_STRIDE = BUNDLE.getString("ModelPropertyStride");
    public static final String MODEL_PROPERTY_CAPACITY = BUNDLE.getString("ModelPropertyCapacity");
    public static final String MODEL_PROPERTY_IS_ENABLED = BUNDLE.getString("ModelPropertyIsEnabled");
    public static final String MODEL_PROPERTY_IS_HARDWARE_SKINNING_PREFERRED = BUNDLE.getString("ModelPropertyIsHardwareSkinningPreferred");
    public static final String MODEL_PROPERTY_VIEW_DIRECTION = BUNDLE.getString("ModelPropertyViewDirection");
    public static final String MODEL_PROPERTY_WALK_DIRECTION = BUNDLE.getString("ModelPropertyWalkDirection");
    public static final String MODEL_PROPERTY_FALL_SPEED = BUNDLE.getString("ModelPropertyFallSpeed");
    public static final String MODEL_PROPERTY_GRAVITY = BUNDLE.getString("ModelPropertyGravity");
    public static final String MODEL_PROPERTY_JUMP_SPEED = BUNDLE.getString("ModelPropertyJumpSpeed");
    public static final String MODEL_PROPERTY_MAX_SLOPE = BUNDLE.getString("ModelPropertyMaxSlope");
    public static final String MODEL_PROPERTY_IS_APPLY_PHYSICS_LOCAL = BUNDLE.getString("ModelPropertyIsApplyPhysicsLocal");
    public static final String MODEL_PROPERTY_IS_USE_VIEW_DIRECTION = BUNDLE.getString("ModelPropertyIsUseViewDirection");
    public static final String MODEL_PROPERTY_IS_KINEMATIC_SPATIAL = BUNDLE.getString("ModelPropertyIsKinematicSpatial");
    public static final String MODEL_PROPERTY_IS_KINEMATIC = BUNDLE.getString("ModelPropertyIsKinematic");
    public static final String MODEL_PROPERTY_ANGULAR_VELOCITY = BUNDLE.getString("ModelPropertyAngularVelocity");
    public static final String MODEL_PROPERTY_LINEAR_FACTOR = BUNDLE.getString("ModelPropertyLinearFactor");
    public static final String MODEL_PROPERTY_ANGULAR_DAMPING = BUNDLE.getString("ModelPropertyAngularDamping");
    public static final String MODEL_PROPERTY_ANGULAR_FACTOR = BUNDLE.getString("ModelPropertyAngularFactor");
    public static final String MODEL_PROPERTY_FRICTION = BUNDLE.getString("ModelPropertyFriction");
    public static final String MODEL_PROPERTY_LINEAR_DAMPING = BUNDLE.getString("ModelPropertyLinearDamping");
    public static final String MODEL_PROPERTY_MASS = BUNDLE.getString("ModelPropertyMass");
    public static final String MODEL_PROPERTY_RESTITUTION = BUNDLE.getString("ModelPropertyRestitution");
    public static final String MODEL_PROPERTY_CURRENT_VALUE = BUNDLE.getString("ModelPropertyCurrentValue");
    public static final String MODEL_PROPERTY_CURRENT_WAY_POINT = BUNDLE.getString("ModelPropertyCurrentWayPoint");
    public static final String MODEL_PROPERTY_DIRECTION_TYPE = BUNDLE.getString("ModelPropertyDirectionType");
    public static final String MODEL_PROPERTY_ANGULAR_SLEEPING_THRESHOLD = BUNDLE.getString("ModelPropertyAngularSleepingThreshold");
    public static final String MODEL_PROPERTY_LOOP_MODE = BUNDLE.getString("ModelPropertyLoopMode");
    public static final String MODEL_PROPERTY_INITIAL_DURATION = BUNDLE.getString("ModelPropertyInitialDuration");
    public static final String MODEL_PROPERTY_SPEED = BUNDLE.getString("ModelPropertySpeed");
    public static final String MODEL_PROPERTY_TIME = BUNDLE.getString("ModelPropertyTime");
    public static final String MODEL_PROPERTY_MARGIN = BUNDLE.getString("ModelPropertyMargin");
    public static final String MODEL_PROPERTY_HALF_EXTENTS = BUNDLE.getString("ModelPropertyHalfExtents");
    public static final String MODEL_PROPERTY_HEIGHT = BUNDLE.getString("ModelPropertyHeight");
    public static final String MODEL_PROPERTY_AXIS = BUNDLE.getString("ModelPropertyAxis");
    public static final String MODEL_PROPERTY_OBJECT_ID = BUNDLE.getString("ModelPropertyObjectId");
    public static final String MODEL_PROPERTY_AXLE = BUNDLE.getString("ModelPropertyAxle");
    public static final String MODEL_PROPERTY_REST_LENGTH = BUNDLE.getString("ModelPropertyRestLength");
    public static final String MODEL_PROPERTY_IS_FRONT = BUNDLE.getString("ModelPropertyIsFront");
    public static final String MODEL_PROPERTY_DAMPING_COMPRESSION = BUNDLE.getString("ModelPropertyDampingCompression");
    public static final String MODEL_PROPERTY_FRICTION_SLIP = BUNDLE.getString("ModelPropertyFrictionSlip");
    public static final String MODEL_PROPERTY_MAX_SUSPENSION_FORCE = BUNDLE.getString("ModelPropertyMaxSuspensionForce");
    public static final String MODEL_PROPERTY_MAX_SUSPENSION_TRAVEL_CM = BUNDLE.getString("ModelPropertyMaxSuspensionTravelCm");
    public static final String MODEL_PROPERTY_DAMPING_RELAXATION = BUNDLE.getString("ModelPropertyDampingRelaxation");
    public static final String MODEL_PROPERTY_SUSPENSION_STIFFNESS = BUNDLE.getString("ModelPropertySuspensionStiffness");
    public static final String MODEL_PROPERTY_ROLL_INFLUENCE = BUNDLE.getString("ModelPropertyRollInfluence");
    public static final String MODEL_PROPERTY_WHEEL_SPATIAL = BUNDLE.getString("ModelPropertyWheelSpatial");
    public static final String MODEL_PROPERTY_LENGTH = BUNDLE.getString("ModelPropertyLength");
    public static final String MODEL_PROPERTY_CURRENT_TIME = BUNDLE.getString("ModelPropertyCurrentTime");
    public static final String MODEL_PROPERTY_POINT = BUNDLE.getString("ModelPropertyPoint");
    public static final String MODEL_PROPERTY_CENTER = BUNDLE.getString("ModelPropertyCenter");
    public static final String MODEL_PROPERTY_VELOCITY_VARIATION = BUNDLE.getString("ModelPropertyVelocityVariation");
    public static final String MODEL_PROPERTY_INITIAL_VELOCITY = BUNDLE.getString("ModelPropertyInitialVelocity");
    public static final String MODEL_PROPERTY_ORIGIN = BUNDLE.getString("ModelPropertyOrigin");
    public static final String MODEL_PROPERTY_RADIAL_VELOCITY = BUNDLE.getString("ModelPropertyRadialVelocity");
    public static final String MODEL_PROPERTY_IS_HORIZONTAL = BUNDLE.getString("ModelPropertyIsHorizontal");
    public static final String MODEL_PROPERTY_IS_TEST_MODE = BUNDLE.getString("ModelPropertyIsTestMode");
    public static final String MODEL_PROPERTY_IS_RANDOM_POINT = BUNDLE.getString("ModelPropertyIsRandomPoint");
    public static final String MODEL_PROPERTY_IS_SEQUENTIAL_FACE = BUNDLE.getString("ModelPropertyIsSequentialFace");
    public static final String MODEL_PROPERTY_IS_SKIP_PATTERN = BUNDLE.getString("ModelPropertyIsSkipPattern");
    public static final String MODEL_PROPERTY_EMISSION_POINT = BUNDLE.getString("ModelPropertyEmissionPoint");
    public static final String MODEL_PROPERTY_MAX_PARTICLES = BUNDLE.getString("ModelPropertyMaxParticles");
    public static final String MODEL_PROPERTY_EMISSION_PER_SECOND = BUNDLE.getString("ModelPropertyEmissionPerSecond");
    public static final String MODEL_PROPERTY_PARTICLES_PER_SECOND = BUNDLE.getString("ModelPropertyParticlesPerSecond");
    public static final String MODEL_PROPERTY_EMITTER_LIFE = BUNDLE.getString("ModelPropertyEmitterLife");
    public static final String MODEL_PROPERTY_EMITTER_DELAY = BUNDLE.getString("ModelPropertyEmitterDelay");
    public static final String MODEL_PROPERTY_IS_TEST_PARTICLES = BUNDLE.getString("ModelPropertyIsTestParticles");
    public static final String MODEL_PROPERTY_IS_FOLLOW_EMITTER = BUNDLE.getString("ModelPropertyIsFollowEmitter");
    public static final String MODEL_PROPERTY_STRETCHING = BUNDLE.getString("ModelPropertyStretching");
    public static final String MODEL_PROPERTY_MAGNITUDE = BUNDLE.getString("ModelPropertyMagnitude");
    public static final String MODEL_PROPERTY_BILLBOARD = BUNDLE.getString("ModelPropertyBillboard");
    public static final String MODEL_PROPERTY_INITIAL_FORCE = BUNDLE.getString("ModelPropertyInitialForce");
    public static final String MODEL_PROPERTY_LIFE = BUNDLE.getString("ModelPropertyLife");
    public static final String MODEL_PROPERTY_COLUMNS = BUNDLE.getString("ModelPropertyColumns");
    public static final String MODEL_PROPERTY_ROWS = BUNDLE.getString("ModelPropertyRows");
    public static final String MODEL_PROPERTY_SPRITE_COUNT = BUNDLE.getString("ModelPropertySpriteCount");
    public static final String MODEL_PROPERTY_IS_FACING_VELOCITY = BUNDLE.getString("ModelPropertyIsFacingVelocity");
    public static final String MODEL_PROPERTY_IS_IN_WORLD_SPACE = BUNDLE.getString("ModelPropertyIsInWorldSpace");
    public static final String MODEL_PROPERTY_IS_RANDOM_ANGLE = BUNDLE.getString("ModelPropertyIsRandomAngle");
    public static final String MODEL_PROPERTY_IS_SELECT_RANDOM_IMAGE = BUNDLE.getString("ModelPropertyIsSelectRandomImage");
    public static final String MODEL_PROPERTY_SIZE = BUNDLE.getString("ModelPropertySize");
    public static final String MODEL_PROPERTY_ROTATE_SPEED = BUNDLE.getString("ModelPropertyRotateSpeed");
    public static final String MODEL_PROPERTY_START_COLOR = BUNDLE.getString("ModelPropertyStartColor");
    public static final String MODEL_PROPERTY_END_COLOR = BUNDLE.getString("ModelPropertyEndColor");
    public static final String MODEL_PROPERTY_MESH_TYPE = BUNDLE.getString("ModelPropertyMeshType");
    public static final String MODEL_PROPERTY_FACE_NORMAL = BUNDLE.getString("ModelPropertyFaceNormal");
    public static final String MODEL_PROPERTY_FIXED_DURATION = BUNDLE.getString("ModelPropertyFixedDuration");
    public static final String MODEL_PROPERTY_IS_RANDOM_START_COLOR = BUNDLE.getString("ModelPropertyIsRandomStartColor");
    public static final String MODEL_PROPERTY_IS_RANDOM_START_SIZE = BUNDLE.getString("ModelPropertyIsRandomStartSize");
    public static final String MODEL_PROPERTY_SIZE_VARIATION_FACTOR = BUNDLE.getString("ModelPropertySizeVariationFactor");
    public static final String MODEL_PROPERTY_IS_RANDOM_START_DESTINATION = BUNDLE.getString("ModelPropertyIsRandomStartDestination");
    public static final String MODEL_PROPERTY_CHANCE = BUNDLE.getString("ModelPropertyChance");
    public static final String MODEL_PROPERTY_STRENGTH = BUNDLE.getString("ModelPropertyStrength");
    public static final String MODEL_PROPERTY_ALIGNMENT = BUNDLE.getString("ModelPropertyAlignment");
    public static final String MODEL_PROPERTY_IS_RANDOM_DIRECTION = BUNDLE.getString("ModelPropertyIsRandomDirection");
    public static final String MODEL_PROPERTY_PULL_CENTER = BUNDLE.getString("ModelPropertyPullCenter");
    public static final String MODEL_PROPERTY_PULL_ALIGNMENT = BUNDLE.getString("ModelPropertyPullAlignment");
    public static final String MODEL_PROPERTY_UP_ALIGNMENT = BUNDLE.getString("ModelPropertyUpAlignment");
    public static final String MODEL_PROPERTY_RADIAL_PULL = BUNDLE.getString("ModelPropertyRadialPull");
    public static final String MODEL_PROPERTY_TANGENT_FORCE = BUNDLE.getString("ModelPropertyTangetForce");
    public static final String MODEL_PROPERTY_ALPHA_INTERPOLATION = BUNDLE.getString("ModelPropertyAlphaInterpolation");
    public static final String MODEL_PROPERTY_COLOR_INTERPOLATION = BUNDLE.getString("ModelPropertyColorInterpolation");
    public static final String MODEL_PROPERTY_DESTINATION_INTERPOLATION = BUNDLE.getString("ModelPropertyDestinationInterpolation");
    public static final String MODEL_PROPERTY_ROTATION_INTERPOLATION = BUNDLE.getString("ModelPropertyRotationInterpolation");
    public static final String MODEL_PROPERTY_SIZE_INTERPOLATION = BUNDLE.getString("ModelPropertySizeInterpolation");
    public static final String MODEL_PROPERTY_ALPHA = BUNDLE.getString("ModelPropertyInfluencerAlpha");
    public static final String MODEL_PROPERTY_FRAME_SEQUENCE = BUNDLE.getString("ModelPropertyFrameSequence");
    public static final String MODEL_PROPERTY_IS_RANDOM_START_IMAGE = BUNDLE.getString("ModelPropertyIsRandomStartImage");
    public static final String MODEL_PROPERTY_IS_ANIMATE = BUNDLE.getString("ModelPropertyIsAnimate");
    public static final String MODEL_PROPERTY_REACTION = BUNDLE.getString("ModelPropertyReaction");
    public static final String MODEL_PROPERTY_IS_RANDOM_SPEED = BUNDLE.getString("ModelPropertyIsRandomSpeed");
    public static final String MODEL_PROPERTY_IS_START_RANDOM_ROTATION_X = BUNDLE.getString("ModelPropertyIsStartRandomRotationX");
    public static final String MODEL_PROPERTY_INTERPOLATION = BUNDLE.getString("ModelPropertyInterpolation");
    public static final String MODEL_PROPERTY_GEOMETRY_LIST = BUNDLE.getString("ModelPropertyGeometryList");
    public static final String MODEL_PROPERTY_GEOMETRY = BUNDLE.getString("ModelPropertyGeometry");
    public static final String MODEL_PROPERTY_AXIS_SAMPLES = BUNDLE.getString("ModelPropertyAxisSamples");
    public static final String MODEL_PROPERTY_RADIAL_SAMPLES = BUNDLE.getString("ModelPropertyRadialSamples");
    public static final String MODEL_PROPERTY_PLANES = BUNDLE.getString("ModelPropertyPlanes");
    public static final String MODEL_PROPERTY_WIDTH = BUNDLE.getString("ModelPropertyWidth");
    public static final String MODEL_PROPERTY_FLIP_COORDS = BUNDLE.getString("ModelPropertyFlipCoords");
    public static final String MODEL_PROPERTY_Z_SAMPLES = BUNDLE.getString("ModelPropertyZSamples");
    public static final String MODEL_PROPERTY_CIRCLE_SAMPLES = BUNDLE.getString("ModelPropertyCircleSamples");
    public static final String MODEL_PROPERTY_INNER_RADIUS = BUNDLE.getString("ModelPropertyInnerRadius");
    public static final String MODEL_PROPERTY_OUTER_RADIUS = BUNDLE.getString("ModelPropertyOuterRadius");
    public static final String MODEL_PROPERTY_NAME = BUNDLE.getString("ModelPropertyName");
    public static final String MODEL_PROPERTY_DATA_TYPE = BUNDLE.getString("ModelPropertyDataType");

    public static final String MATERIAL_MODEL_PROPERTY_CONTROL_NO_TEXTURE = BUNDLE.getString("MaterialModelPropertyControlNoTexture");
    public static final String MATERIAL_MODEL_PROPERTY_CONTROL_NO_MATERIAL = BUNDLE.getString("MaterialModelPropertyControlNoMaterial");

    public static final String ABSTRACT_ELEMENT_PROPERTY_CONTROL_NO_ELEMENT = BUNDLE.getString("AbstractElementPropertyControlNoElement");

    public static final String LAYER_PROPERTY_CONTROL_NO_LAYER = BUNDLE.getString("LayerPropertyControlNoLayer");

    public static final String AUDIO_KEY_PROPERTY_CONTROL_NO_AUDIO = BUNDLE.getString("AudioKeyPropertyControlNoAudio");

    public static final String CHOOSE_FOLDER_CONTROL_NO_FOLDER = BUNDLE.getString("ChooseFolderControlNoFolder");

    public static final String RENAME_DIALOG_TITLE = BUNDLE.getString("RenameDialogTitle");
    public static final String RENAME_DIALOG_NEW_NAME_LABEL = BUNDLE.getString("RenameDialogNewNameLabel");
    public static final String RENAME_DIALOG_BUTTON_OK = BUNDLE.getString("RenameDialogButtonOk");
    public static final String RENAME_DIALOG_BUTTON_CANCEL = BUNDLE.getString("RenameDialogButtonCancel");

    public static final String PLAY_ANIMATION_SETTINGS_DIALOG_TITLE = BUNDLE.getString("PlayAnimationSettingsDialogTitle");
    public static final String PLAY_ANIMATION_SETTINGS_DIALOG_BUTTON_OK = BUNDLE.getString("PlayAnimationSettingsDialogButtonOk");

    public static final String MANUAL_EXTRACT_ANIMATION_DIALOG_TITLE = BUNDLE.getString("ManualExtractAnimationDialogTitle");
    public static final String MANUAL_EXTRACT_ANIMATION_DIALOG_NAME = BUNDLE.getString("ManualExtractAnimationDialogName");
    public static final String MANUAL_EXTRACT_ANIMATION_DIALOG_NAME_EXAMPLE = BUNDLE.getString("ManualExtractAnimationDialogNameExample");
    public static final String MANUAL_EXTRACT_ANIMATION_DIALOG_START_FRAME = BUNDLE.getString("ManualExtractAnimationDialogStartFrame");
    public static final String MANUAL_EXTRACT_ANIMATION_DIALOG_END_FRAME = BUNDLE.getString("ManualExtractAnimationDialogEndFrame");
    public static final String MANUAL_EXTRACT_ANIMATION_DIALOG_BUTTON_OK = BUNDLE.getString("ManualExtractAnimationDialogButtonOk");

    public static final String QUESTION_DIALOG_TITLE = BUNDLE.getString("QuestionDialogTitle");
    public static final String QUESTION_DIALOG_BUTTON_OK = BUNDLE.getString("QuestionDialogButtonOk");
    public static final String QUESTION_DIALOG_BUTTON_CANCEL = BUNDLE.getString("QuestionDialogButtonCancel");

    public static final String FOLDER_CREATOR_DESCRIPTION = BUNDLE.getString("FolderCreatorDescription");
    public static final String FOLDER_CREATOR_TITLE = BUNDLE.getString("FolderCreatorTitle");
    public static final String FOLDER_CREATOR_FILE_NAME_LABEL = BUNDLE.getString("FolderCreatorFileNameLabel");

    public static final String EMPTY_FILE_CREATOR_DESCRIPTION = BUNDLE.getString("EmptyFileCreatorDescription");
    public static final String EMPTY_FILE_CREATOR_TITLE = BUNDLE.getString("EmptyFileCreatorTitle");

    public static final String IMAGE_VIEWER_EDITOR_NAME = BUNDLE.getString("ImageViewerEditorName");

    public static final String AUDIO_VIEWER_EDITOR_NAME = BUNDLE.getString("AudioViewerEditorName");
    public static final String AUDIO_VIEWER_EDITOR_DURATION_LABEL = BUNDLE.getString("AudioViewerEditorDurationLabel");
    public static final String AUDIO_VIEWER_EDITOR_BITS_PER_SAMPLE_LABEL = BUNDLE.getString("AudioViewerEditorBitsPerSampleLabel");
    public static final String AUDIO_VIEWER_EDITOR_CHANNELS_LABEL = BUNDLE.getString("AudioViewerEditorChannelsLabel");
    public static final String AUDIO_VIEWER_EDITOR_DATA_TYPE_LABEL = BUNDLE.getString("AudioViewerEditorDataTypeLabel");
    public static final String AUDIO_VIEWER_EDITOR_SAMPLE_RATE_LABEL = BUNDLE.getString("AudioViewerEditorSampleRateLabel");

    public static final String CREATE_SKY_DIALOG_TITLE = BUNDLE.getString("CreateSkyDialogTitle");
    public static final String CREATE_SKY_DIALOG_SKY_TYPE_SINGLE = BUNDLE.getString("CreateSkyDialogSkyTypeSingle");
    public static final String CREATE_SKY_DIALOG_SKY_TYPE_MULTIPLE = BUNDLE.getString("CreateSkyDialogSkyTypeMultiple");
    public static final String CREATE_SKY_DIALOG_SKY_TYPE_LABEL = BUNDLE.getString("CreateSkyDialogSkyTypeLabel");
    public static final String CREATE_SKY_DIALOG_NORMAL_SCALE_LABEL = BUNDLE.getString("CreateSkyDialogNormalScaleLabel");
    public static final String CREATE_SKY_DIALOG_TEXTURE_LABEL = BUNDLE.getString("CreateSkyDialogTextureLabel");
    public static final String CREATE_SKY_DIALOG_TEXTURE_TYPE_LABEL = BUNDLE.getString("CreateSkyDialogTextureTypeLabel");
    public static final String CREATE_SKY_DIALOG_FLIP_Y_LABEL = BUNDLE.getString("CreateSkyDialogFlipYLabel");
    public static final String CREATE_SKY_DIALOG_NORTH_LABEL = BUNDLE.getString("CreateSkyDialogNorthLabel");
    public static final String CREATE_SKY_DIALOG_SOUTH_LABEL = BUNDLE.getString("CreateSkyDialogSouthLabel");
    public static final String CREATE_SKY_DIALOG_EAST_LABEL = BUNDLE.getString("CreateSkyDialogEastLabel");
    public static final String CREATE_SKY_DIALOG_WEST_LABEL = BUNDLE.getString("CreateSkyDialogWestLabel");
    public static final String CREATE_SKY_DIALOG_TOP_LABEL = BUNDLE.getString("CreateSkyDialogTopLabel");
    public static final String CREATE_SKY_DIALOG_BOTTOM_LABEL = BUNDLE.getString("CreateSkyDialogBottomLabel");

    public static final String SIMPLE_DIALOG_BUTTON_OK = BUNDLE.getString("SimpleDialogButtonOk");
    public static final String SIMPLE_DIALOG_BUTTON_CANCEL = BUNDLE.getString("SimpleDialogButtonCancel");

    public static final String EMPTY_MODEL_CREATOR_DESCRIPTION = BUNDLE.getString("EmptyModelCreatorDescription");
    public static final String EMPTY_MODEL_CREATOR_TITLE = BUNDLE.getString("EmptyModelCreatorTitle");
    public static final String EMPTY_SCENE_CREATOR_DESCRIPTION = BUNDLE.getString("EmptySceneCreatorDescription");

    public static final String DEFAULT_SCENE_CREATOR_DESCRIPTION = BUNDLE.getString("DefaultSceneCreatorDescription");

    public static final String EMPTY_SCENE_CREATOR_TITLE = BUNDLE.getString("EmptySceneCreatorTitle");

    public static final String DEFAULT_SCENE_CREATOR_TITLE = BUNDLE.getString("DefaultSceneCreatorTitle");

    public static final String GLSL_FILE_EDITOR_NAME = BUNDLE.getString("GLSLFileEditorName");

    public static final String MATERIAL_DEFINITION_FILE_EDITOR_NAME = BUNDLE.getString("MaterialDefinitionFileEditorName");

    public static final String GENERATE_TANGENTS_DIALOG_TITLE = BUNDLE.getString("GenerateTangentsDialogTitle");
    public static final String GENERATE_TANGENTS_DIALOG_ALGORITHM_LABEL = BUNDLE.getString("GenerateTangentsDialogAlgorithmLabel");
    public static final String GENERATE_TANGENTS_DIALOG_SPLIT_MIRRORED = BUNDLE.getString("GenerateTangentsDialogSplitMirrored");
    public static final String GENERATE_TANGENTS_DIALOG_BUTTON_OK = BUNDLE.getString("GenerateTangentsDialogButtonOk");
    public static final String GENERATE_LOD_DIALOG_TITLE = BUNDLE.getString("GenerateLoDDialogTitle");
    public static final String GENERATE_LOD_DIALOG_METHOD = BUNDLE.getString("GenerateLoDDialogMethod");
    public static final String GENERATE_LOD_DIALOG_BUTTON_GENERATE = BUNDLE.getString("GenerateLoDDialogButtonGenerate");

    public static final String BOUNDING_VOLUME_MODEL_PROPERTY_CONTROL_NAME = BUNDLE.getString("BoundingVolumeModelPropertyControlName");
    public static final String BOUNDING_VOLUME_MODEL_PROPERTY_CONTROL_SPHERE = BUNDLE.getString("BoundingVolumeModelPropertyControlSphere");
    public static final String BOUNDING_VOLUME_MODEL_PROPERTY_CONTROL_SPHERE_RADIUS = BUNDLE.getString("BoundingVolumeModelPropertyControlSphereRadius");
    public static final String BOUNDING_VOLUME_MODEL_PROPERTY_CONTROL_BOX = BUNDLE.getString("BoundingVolumeModelPropertyControlBox");

    public static final String NODE_SELECTOR_DIALOG_TITLE = BUNDLE.getString("NodeSelectorDialogTitle");
    public static final String NODE_SELECTOR_DIALOG_BUTTON = BUNDLE.getString("NodeSelectorDialogButton");

    public static final String GEOMETRY_SELECTOR_DIALOG_TITLE = BUNDLE.getString("GeometrySelectorDialogTitle");

    public static final String LIGHT_SELECTOR_DIALOG_TITLE = BUNDLE.getString("LightSelectorDialogTitle");

    public static final String LOG_VIEW_TITLE = BUNDLE.getString("LogViewTitle");

    public static final String CREATE_SCENE_APP_STATE_DIALOG_TITLE = BUNDLE.getString("CreateSceneAppStateDialogTitle");
    public static final String CREATE_SCENE_APP_STATE_DIALOG_BUILT_IN = BUNDLE.getString("CreateSceneAppStateDialogBuiltIn");
    public static final String CREATE_SCENE_APP_STATE_DIALOG_CUSTOM_BOX = BUNDLE.getString("CreateSceneAppStateDialogCustomBox");
    public static final String CREATE_SCENE_APP_STATE_DIALOG_CUSTOM_FIELD = BUNDLE.getString("CreateSceneAppStateDialogCustomField");
    public static final String CREATE_SCENE_FILTER_DIALOG_TITLE = BUNDLE.getString("CreateSceneFilterDialogTitle");
    public static final String CREATE_SCENE_FILTER_DIALOG_BUILT_IN = BUNDLE.getString("CreateSceneFilterDialogBuiltIn");
    public static final String CREATE_SCENE_FILTER_DIALOG_CUSTOM_BOX = BUNDLE.getString("CreateSceneFilterDialogCustomBox");
    public static final String CREATE_SCENE_FILTER_DIALOG_CUSTOM_FIELD = BUNDLE.getString("CreateSceneFilterDialogCustomField");

    public static final String ADD_USER_DATA_DIALOG_TITLE = BUNDLE.getString("AddUserDataDialogTitle");
    public static final String ADD_USER_DATA_DIALOG_BUTTON_OK = BUNDLE.getString("AddUserDataDialogButtonOk");

    public static final String CREATE_CUSTOM_CONTROL_DIALOG_TITLE = BUNDLE.getString("CreateCustomControlDialogTitle");
    public static final String CREATE_CUSTOM_CONTROL_DIALOG_BUILT_IN = BUNDLE.getString("CreateCustomControlDialogBuiltIn");
    public static final String CREATE_CUSTOM_CONTROL_DIALOG_CUSTOM_BOX = BUNDLE.getString("CreateCustomControlDialogCustomBox");
    public static final String CREATE_CUSTOM_CONTROL_DIALOG_CUSTOM_FIELD = BUNDLE.getString("CreateCustomControlDialogCustomField");
    public static final String CREATE_BOX_COLLISION_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateBoxCollisionShapeDialogTitle");
    public static final String CREATE_SPHERE_COLLISION_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateSphereCollisionShapeDialogTitle");
    public static final String CREATE_CYLINDER_COLLISION_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateCylinderCollisionShapeDialogTitle");
    public static final String CREATE_CONE_COLLISION_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateConeCollisionShapeDialogTitle");
    public static final String CREATE_CAPSULE_COLLISION_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateCapsuleCollisionShapeDialogTitle");

    public static final String ADD_VEHICLE_WHEEL_DIALOG_TITLE = BUNDLE.getString("AddVehicleWheelDialogTitle");

    public static final String CREATE_TERRAIN_DIALOG_TITLE = BUNDLE.getString("CreateTerrainDialogTitle");
    public static final String CREATE_TERRAIN_DIALOG_BASE_TEXTURE = BUNDLE.getString("CreateTerrainDialogBaseTexture");
    public static final String CREATE_TERRAIN_DIALOG_FOLDER_ALPHA_TEXTURE = BUNDLE.getString("CreateTerrainDialogFolderAlphaTexture");
    public static final String CREATE_TERRAIN_DIALOG_TOTAL_SIZE = BUNDLE.getString("CreateTerrainDialogTotalSize");
    public static final String CREATE_TERRAIN_DIALOG_PATCH_SIZE = BUNDLE.getString("CreateTerrainDialogPatchSize");
    public static final String CREATE_TERRAIN_DIALOG_ALPHA_BLEND_TEXTURE_SIZE = BUNDLE.getString("CreateTerrainDialogAlphaBlendTextureSize");
    public static final String CREATE_TERRAIN_DIALOG_TERRAIN_TYPE = BUNDLE.getString("CreateTerrainDialogTerrainType");
    public static final String CREATE_TERRAIN_DIALOG_TERRAIN_TYPE_FLAT = BUNDLE.getString("CreateTerrainDialogTerrainTypeFlat");
    public static final String CREATE_TERRAIN_DIALOG_TERRAIN_TYPE_IMAGE_BASED = BUNDLE.getString("CreateTerrainDialogTerrainTypeImageBased");
    public static final String CREATE_TERRAIN_DIALOG_TERRAIN_TYPE_HILL = BUNDLE.getString("CreateTerrainDialogTerrainTypeHill");
    public static final String CREATE_TERRAIN_DIALOG_HEIGHT_MAP_IMAGE = BUNDLE.getString("CreateTerrainDialogHeightMapImage");
    public static final String CREATE_TERRAIN_DIALOG_HEIGHT_SMOOTH = BUNDLE.getString("CreateTerrainDialogHeightSmooth");
    public static final String CREATE_TERRAIN_DIALOG_HEIGHT_SCALE = BUNDLE.getString("CreateTerrainDialogHeightScale");
    public static final String CREATE_TERRAIN_DIALOG_ITERATIONS = BUNDLE.getString("CreateTerrainDialogIterations");
    public static final String CREATE_TERRAIN_DIALOG_FLATTENING = BUNDLE.getString("CreateTerrainDialogFlattening");
    public static final String CREATE_TERRAIN_DIALOG_MIN_RADIUS = BUNDLE.getString("CreateTerrainDialogMinRadius");
    public static final String CREATE_TERRAIN_DIALOG_MAX_RADIUS = BUNDLE.getString("CreateTerrainDialogMaxRadius");
    public static final String CREATE_PARTICLE_EMITTER_POINT_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateParticleEmitterPointShapeDialogTitle");
    public static final String CREATE_PARTICLE_EMITTER_BOX_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateParticleEmitterBoxShapeDialogTitle");
    public static final String CREATE_PARTICLE_EMITTER_SPHERE_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateParticleEmitterSphereShapeDialogTitle");
    public static final String CREATE_PARTICLE_EMITTER_CYLINDER_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateParticleEmitterSphereShapeDialogTitle");
    public static final String CREATE_PARTICLE_EMITTER_DOME_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateParticleEmitterDomeShapeDialogTitle");
    public static final String CREATE_PARTICLE_EMITTER_QUAD_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateParticleEmitterQuadShapeDialogTitle");
    public static final String CREATE_PARTICLE_EMITTER_TORUS_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateParticleEmitterTorusShapeDialogTitle");
    public static final String CREATE_PARTICLE_EMITTER_TRIANGLE_SHAPE_DIALOG_TITLE = BUNDLE.getString("CreateParticleEmitterTriangleShapeDialogTitle");

    public static final String EDITING_COMPONENT_BRUSH_SIZE = BUNDLE.getString("EditingComponentBrushSize");
    public static final String EDITING_COMPONENT_BRUSH_POWER = BUNDLE.getString("EditingComponentBrushPower");
    public static final String EDITING_COMPONENT_SMOOTHLY = BUNDLE.getString("EditingComponentSmoothly");
    public static final String EDITING_COMPONENT_LIMITED = BUNDLE.getString("EditingComponentLimited");
    public static final String EDITING_COMPONENT_USE_MARKER = BUNDLE.getString("EditingComponentUseMarker");
    public static final String EDITING_COMPONENT_LEVEL = BUNDLE.getString("EditingComponentLevel");
    public static final String EDITING_COMPONENT_ROUGHNESS = BUNDLE.getString("EditingComponentRoughness");
    public static final String EDITING_COMPONENT_FREQUENCY = BUNDLE.getString("EditingComponentFrequency");
    public static final String EDITING_COMPONENT_LACUNARITY = BUNDLE.getString("EditingComponentLacunarity");
    public static final String EDITING_COMPONENT_OCTAVES = BUNDLE.getString("EditingComponentOctaves");
    public static final String EDITING_COMPONENT_SCALE = BUNDLE.getString("EditingComponentScale");
    public static final String EDITING_COMPONENT_TRI_PLANAR = BUNDLE.getString("EditingComponentTriPlanar");
    public static final String EDITING_COMPONENT_SHININESS = BUNDLE.getString("EditingComponentShininess");
    public static final String EDITING_COMPONENT_LAYER = BUNDLE.getString("EditingComponentLayer");

    public static final String MODEL_CONVERTER_DIALOG_TITLE = BUNDLE.getString("ModelConverterDialogTitle");
    public static final String MODEL_CONVERTER_DIALOG_RESULT_NAME = BUNDLE.getString("ModelConverterDialogResultName");
    public static final String MODEL_CONVERTER_DIALOG_DESTINATION_FOLDER = BUNDLE.getString("ModelConverterDialogDestinationFolder");
    public static final String MODEL_CONVERTER_DIALOG_EXPORT_MATERIALS = BUNDLE.getString("ModelConverterDialogExportMaterials");
    public static final String MODEL_CONVERTER_DIALOG_MATERIAL_FOLDER = BUNDLE.getString("ModelConverterDialogMaterialsFolder");
    public static final String MODEL_CONVERTER_DIALOG_OVERWRITE_MATERIALS = BUNDLE.getString("ModelConverterDialogOverwriteMaterials");
    public static final String MODEL_CONVERTER_DIALOG_BUTTON_OK = BUNDLE.getString("ModelConverterDialogButtonOk");

    public static final String CHECK_NEW_VERSION_DIALOG_TITLE = BUNDLE.getString("CheckNewVersionDialogTitle");
    public static final String CHECK_NEW_VERSION_DIALOG_HYPERLINK = BUNDLE.getString("CheckNewVersionDialogHyperText");
    public static final String CHECK_NEW_VERSION_DIALOG_HEADER_TEXT = BUNDLE.getString("CheckNewVersionDialogHeaderText");

    public static final String EDITOR_SCRIPTING_COMPONENT_HEADERS = BUNDLE.getString("EditorScriptingComponentHeaders");
    public static final String EDITOR_SCRIPTING_COMPONENT_BODY = BUNDLE.getString("EditorScriptingComponentBody");
    public static final String EDITOR_SCRIPTING_COMPONENT_RUN = BUNDLE.getString("EditorScriptingComponentRun");

    public static final String ABOUT_DIALOG_TITLE = BUNDLE.getString("AboutDialogTitle");
    public static final String ABOUT_DIALOG_VERSION = BUNDLE.getString("AboutDialogVersion");
    public static final String ABOUT_DIALOG_PROJECT_HOME = BUNDLE.getString("AboutDialogProjectHome");
    public static final String ABOUT_DIALOG_FORUM_THREAD = BUNDLE.getString("AboutDialogForumThread");
    public static final String ABOUT_DIALOG_USED_LIBRARIES = BUNDLE.getString("AboutDialogUsedLibraries");
    public static final String ABOUT_DIALOG_USED_ICONS = BUNDLE.getString("AboutDialogUsedIcons");
    public static final String ABOUT_DIALOG_BUTTON_OK = BUNDLE.getString("AboutDialogButtonOk");

    public static final String RESOURCE_PROPERTY_EDIT_CONTROL_NOTHING_IS_SELECTED = BUNDLE.getString("ResourcePropertyEditControlNothingIsSelected");
}
